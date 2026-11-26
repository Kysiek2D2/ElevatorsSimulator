package com.elevatorsimulator.domain;

import java.util.Objects;

/**
 * A physical person. Tracked so strategies can be compared by wait and ride times.
 * The destination is known to the person up front, but the system only learns it
 * when the passenger boards and presses the button inside the car.
 */
public class Passenger {

    private final int id;
    private final Floor startFloor;
    private final Floor destinationFloor;
    private PassengerStatus status = PassengerStatus.WAITING;

    // null = has not happened yet (0 is a valid tick)
    private Integer timeWhenCalledElevator;
    private Integer timeWhenPickedUp;
    private Integer timeWhenReachedDestinationFloor;

    public Passenger(int id, Floor startFloor, Floor destinationFloor) {
        this.id = id;
        this.startFloor = Objects.requireNonNull(startFloor, "startFloor");
        this.destinationFloor = Objects.requireNonNull(destinationFloor, "destinationFloor");
    }

    public void calledElevator(int now) {
        timeWhenCalledElevator = now;
    }

    public void pickedUp(int now) {
        requireStatus(PassengerStatus.WAITING);
        status = PassengerStatus.RIDING;
        timeWhenPickedUp = now;
    }

    public void delivered(int now) {
        requireStatus(PassengerStatus.RIDING);
        status = PassengerStatus.DELIVERED;
        timeWhenReachedDestinationFloor = now;
    }

    public boolean isWaitingAt(Floor floor) {
        return status == PassengerStatus.WAITING && startFloor == floor;
    }

    private void requireStatus(PassengerStatus expected) {
        if (status != expected) {
            throw new IllegalStateException(this + " is " + status + ", expected " + expected);
        }
    }

    public int id() {
        return id;
    }

    public Floor startFloor() {
        return startFloor;
    }

    public Floor destinationFloor() {
        return destinationFloor;
    }

    public PassengerStatus status() {
        return status;
    }

    public Integer timeWhenCalledElevator() {
        return timeWhenCalledElevator;
    }

    public Integer timeWhenPickedUp() {
        return timeWhenPickedUp;
    }

    public Integer timeWhenReachedDestinationFloor() {
        return timeWhenReachedDestinationFloor;
    }

    @Override
    public String toString() {
        return "P" + id + "(" + startFloor.id() + "->" + destinationFloor.id() + ")";
    }
}
