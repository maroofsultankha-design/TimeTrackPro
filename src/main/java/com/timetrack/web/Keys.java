package com.timetrack.web;

/** Names of the attributes stored in the session and the servlet context. */
public final class Keys {
    private Keys() { }

    public static final String APP = "timetrack.app";              // ServletContext: AppContext
    public static final String USER = "timetrack.user";            // Session: signed-in User
    public static final String CSRF = "timetrack.csrf";            // Session: anti-forgery token
    public static final String FLASH_TYPE = "timetrack.flash.type"; // Session: one-time message
    public static final String FLASH_TEXT = "timetrack.flash.text";
    public static final String FORM = "timetrack.form";            // Session: re-fill form after an error
    public static final String TIMER_START = "timetrack.timer.start"; // Session: millis when the timer started
    public static final String TIMER_TASK = "timetrack.timer.task";
}
