package com.timetrack.exception;

/** Unchecked exception raised when a timer action is illegal in the current state (e.g. pause while idle). */
public class InvalidTimerStateException extends RuntimeException {
    public InvalidTimerStateException(String message) { super(message); }
}
