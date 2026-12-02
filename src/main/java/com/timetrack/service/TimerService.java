package com.timetrack.service;

import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.InvalidTimerStateException;
import com.timetrack.exception.ValidationException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

/**
 * Stop-watch that runs on its own worker thread (multithreading).
 * All state-changing methods are {@code synchronized} so the UI thread and the
 * timer thread never see a half-updated state (synchronization).
 * When stopped, the session is saved as a normal time log for the signed-in user.
 */
public class TimerService implements Runnable {

    /** The three states of the timer state machine. */
    public enum State { IDLE, RUNNING, PAUSED }

    private final TimeLogService logService;
    private final int userId;
    private final Consumer<Long> tickListener;   // called ~4x per second while running

    private Thread worker;
    private State state = State.IDLE;
    private String task = "";
    private LocalDateTime startedAt;
    private Instant segmentStart;                 // start of the current running segment
    private long accumulatedSeconds;              // seconds from earlier segments (before pauses)

    public TimerService(TimeLogService logService, int userId, Consumer<Long> tickListener) {
        this.logService = logService;
        this.userId = userId;
        this.tickListener = tickListener;
    }

    /** Starts timing the given task. */
    public synchronized void start(String taskDescription) {
        if (state != State.IDLE) throw new InvalidTimerStateException("A timer is already active.");
        this.task = taskDescription;
        this.startedAt = LocalDateTime.now();
        this.segmentStart = Instant.now();
        this.accumulatedSeconds = 0;
        this.state = State.RUNNING;
        worker = new Thread(this, "timer-thread");
        worker.setDaemon(true);                   // never blocks application exit
        worker.start();
    }

    public synchronized void pause() {
        if (state != State.RUNNING) throw new InvalidTimerStateException("Timer is not running.");
        accumulatedSeconds += Duration.between(segmentStart, Instant.now()).getSeconds();
        state = State.PAUSED;
    }

    public synchronized void resume() {
        if (state != State.PAUSED) throw new InvalidTimerStateException("Timer is not paused.");
        segmentStart = Instant.now();
        state = State.RUNNING;
    }

    /**
     * Stops the timer and saves the session as a time log (start/end rounded to the minute).
     * If saving fails the timer keeps its state so no tracked time is lost.
     * @return confirmation message
     */
    public synchronized String stop() throws ValidationException, DatabaseException {
        if (state == State.IDLE) throw new InvalidTimerStateException("No active timer to stop.");
        if (getElapsedSeconds() < 60) {
            throw new ValidationException("Sessions shorter than one minute are not saved. "
                    + "Keep working, or press Discard.");
        }
        LocalDateTime start = startedAt.truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime end = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        if (!end.toLocalDate().equals(start.toLocalDate())) {   // sessions crossing midnight end at 23:59
            end = start.toLocalDate().atTime(23, 59);
        }
        String message = logService.addLog(userId, start.toLocalDate(), start.toLocalTime(), end.toLocalTime(), task);
        reset();
        return message;
    }

    /** Throws the running session away without saving. */
    public synchronized void discard() {
        if (state == State.IDLE) throw new InvalidTimerStateException("No active timer to discard.");
        reset();
    }

    private void reset() {
        state = State.IDLE;
        if (worker != null) worker.interrupt();
        worker = null;
    }

    public synchronized long getElapsedSeconds() {
        switch (state) {
            case RUNNING: return accumulatedSeconds + Duration.between(segmentStart, Instant.now()).getSeconds();
            case PAUSED:  return accumulatedSeconds;
            default:      return 0;
        }
    }

    public synchronized State getState() { return state; }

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
