package com.elevatorsimulator.domain;

/**
 * A physical floor with an UP and a DOWN call button.
 * Exactly one instance exists per floor; it is owned by {@link Building}.
 */
public class Floor {

    private final int id;
    private boolean upPressed;
    private boolean downPressed;

    public Floor(int id) {
        this.id = id;
    }

    public void pressUp() {
        upPressed = true;
    }

    public void pressDown() {
        downPressed = true;
    }

    public void resetButtons() {
        upPressed = false;
        downPressed = false;
    }

    public int id() {
        return id;
    }

    public boolean isUpPressed() {
        return upPressed;
    }

    public boolean isDownPressed() {
        return downPressed;
    }

    @Override
    public String toString() {
        return "Floor " + id;
    }
}
