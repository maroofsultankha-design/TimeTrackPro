package com.timetrack.exception;

/** Checked exception that wraps any SQL/connection problem so the UI never sees raw SQLExceptions. */
public class DatabaseException extends Exception {
    public DatabaseException(String message, Throwable cause) { super(message, cause); }
    public DatabaseException(String message) { super(message); }
}
