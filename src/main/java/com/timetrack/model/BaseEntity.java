package com.timetrack.model;

/**
 * Abstract parent of all named database entities (inheritance).
 * Sub-classes must describe themselves by overriding {@link #getSummary()} (polymorphism).
 */
public abstract class BaseEntity implements Trackable {
    protected int id;
    protected String name;

    protected BaseEntity(int id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    /** Text shown in Swing lists. */
    @Override public String toString() { return name; }
}
