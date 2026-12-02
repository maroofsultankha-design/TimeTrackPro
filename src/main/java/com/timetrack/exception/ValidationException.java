package com.timetrack.exception;

/** Checked exception for invalid user input (empty fields, bad times, duplicate email...). */
public class ValidationException extends Exception {
    public ValidationException(String message) { super(message); }
}
