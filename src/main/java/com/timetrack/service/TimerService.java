package com.timetrack.service;

import com.timetrack.dao.GenericDAO;
import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.InvalidTimerStateException;
import com.timetrack.model.TimeEntry;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.function.Consumer;

/**
 * Stop-watch that runs on its own worker thread (multithreading).
 * All state-changing methods are {@code synchronized} so the UI thread and the
 * timer thread never see a half-updated state (synchronization).
 * Elapsed time is computed from wall-clock instants, so it never drifts.
 */
public class TimerService implements Runnable {

    /** The three states of the timer state machine. */
    public enum State { IDLE, RUNNING, PAUSED }

    private final GenericDAO<TimeEntry> entryDAO;
    private final Consumer<Long> tickListener;   // called ~4x per second while running

    private Thread worker;
    private State state = State.IDLE;
    private int taskId;
    private LocalDateTime startedAt;
    private Instant segmentStart;                 // start of the current running segment
    private long accumulatedSeconds;              // seconds from earlier segments (before pauses)

    public TimerService(GenericDAO<TimeEntry> entryDAO, Consumer<Long> tickListener) {
        this.entryDAO = entryDAO;
        this.tickListener = tickListener;
    }

    /** Starts timing the given task. */
    public synchronized void start(int taskId) {
        if (state != State.IDLE) throw new InvalidTimerStateException("A timer is already active.");
        this.taskId = taskId;
        this.startedAt = LocalDateTime.now();
        this.segmentStart = Instant.now();
        this.accumulatedSeconds = 0;
        this.state = State.RUNNING;
        worker = new Thread(this, "timer-thread");
        worker.setDaemon(true);                   // never blocks application exit
        worker.start();
    }

    /** Pauses a running timer. */
    public synchronized void pause() {
        if (state != State.RUNNING) throw new InvalidTimerStateException("Timer is not running.");
        accumulatedSeconds += Duration.between(segmentStart, Instant.now()).getSeconds();
        state = State.PAUSED;
    }

    /** Continues a paused timer. */
    public synchronized void resume() {
        if (state != State.PAUSED) throw new InvalidTimerStateException("Timer is not paused.");
        segmentStart = Instant.now();
        state = State.RUNNING;
    }

    /**
     * Stops the timer and saves the session. If saving fails the timer keeps its
     * state, so the user can retry without losing the tracked time.
     */
    public synchronized TimeEntry stop() throws DatabaseException {
        if (state == State.IDLE) throw new InvalidTimerStateException("No active timer to stop.");
        long total = getElapsedSeconds();
        TimeEntry entry = new TimeEntry(0, taskId, startedAt, LocalDateTime.now(), total);
        entry.setId(entryDAO.add(entry));         // may throw DatabaseException
        state = State.IDLE;
        worker.interrupt();
        worker = null;
        return entry;
    }

    public synchronized long getElapsedSeconds() {
        switch (state) {
            case RUNNING: return accumulatedSeconds + Duration.between(segmentStart, Instant.now()).getSeconds();
            case PAUSED:  return accumulatedSeconds;
            default:      return 0;
        }
    }

    public synchronized State getState() { return state; }
    public synchronized int getActiveTaskId() { return taskId; }

    /** Worker thread body: wakes up regularly and reports the elapsed time. */
    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (getState() == State.RUNNING) tickListener.accept(getElapsedSeconds());
        }
    }
}
