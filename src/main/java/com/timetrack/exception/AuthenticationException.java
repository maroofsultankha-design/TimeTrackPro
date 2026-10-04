package com.timetrack.exception;

/** Thrown when registration or login fails (bad input, duplicate user, wrong password). */
public class AuthenticationException extends Exception {
    public AuthenticationException(String message) { super(message); }
}
