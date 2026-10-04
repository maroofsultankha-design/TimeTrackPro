package com.timetrack.model;

/** Anything that can be shown in a list/report and described in one line. */
public interface Trackable {
    int getId();
    String getSummary();
}
