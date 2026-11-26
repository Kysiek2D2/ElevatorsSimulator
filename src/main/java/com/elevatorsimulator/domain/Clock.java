package com.elevatorsimulator.domain;

/**
 * Simulation time. One tick = an elevator moves one floor, or stops at a floor.
 * Kept separate from the building so time is never mixed into the physical model.
 */
public class Clock {

    private int time = 0;

    /** Advances time by one tick and returns the new time. */
    public int tickTime() {
        return ++time;
    }

    public int now() {
        return time;
    }
}
