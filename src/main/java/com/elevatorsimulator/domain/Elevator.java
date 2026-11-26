package com.elevatorsimulator.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.SequencedSet;

/**
 * A physical elevator car. It knows where it is, which floors it still has to visit,
 * and who is riding. It does not decide anything: the controller (via strategies)
 * tells it where to go next, and the elevator only moves one floor at a time.
 */
public class Elevator {

    private final int id;
    private int currentFloor;
    // Insertion-ordered and duplicate-free: a floor requested twice is stored once.
    private final LinkedHashSet<Floor> destinations = new LinkedHashSet<>();
    private Floor nextDestination; // null = no destination (idle)
    private final List<Passenger> passengers = new ArrayList<>();

    public Elevator(int id, int startFloor) {
        this.id = id;
        this.currentFloor = startFloor;
    }

    public ElevatorDirection direction() {
        if (nextDestination == null || nextDestination.id() == currentFloor) {
            return ElevatorDirection.IDLE;
        }
        return nextDestination.id() > currentFloor ? ElevatorDirection.UP : ElevatorDirection.DOWN;
    }

    public void addDestination(Floor floor) {
        destinations.add(floor);
    }

    public void removeDestination(Floor floor) {
        destinations.remove(floor);
        if (nextDestination == floor) {
            nextDestination = null;
        }
    }

    public boolean hasDestination(Floor floor) {
        return destinations.contains(floor);
    }

    /** @param floor the floor to travel to next, or null when there is nothing to do */
    public void setNextDestination(Floor floor) {
        if (floor != null && !destinations.contains(floor)) {
            throw new IllegalArgumentException(floor + " is not a destination of elevator " + id);
        }
        nextDestination = floor;
    }

    public boolean isAt(Floor floor) {
        return currentFloor == floor.id();
    }

    /** Moves one floor toward {@link #nextDestination()}. */
    public void moveOneFloor() {
        if (nextDestination == null) {
            throw new IllegalStateException("Elevator " + id + " has no destination to move toward");
        }
        if (nextDestination.id() == currentFloor) {
            throw new IllegalStateException("Elevator " + id + " is already at " + nextDestination);
        }
        currentFloor += nextDestination.id() > currentFloor ? 1 : -1;
    }

    public void board(Passenger passenger) {
        passengers.add(passenger);
    }

    /** Removes and returns the riders whose destination is the given floor. */
    public List<Passenger> unloadAt(Floor floor) {
        List<Passenger> leaving = passengers.stream()
                .filter(p -> p.destinationFloor() == floor)
                .toList();
        passengers.removeAll(leaving);
        return leaving;
    }

    public int id() {
        return id;
    }

    public int currentFloor() {
        return currentFloor;
    }

    /** Read-only view, in the order the floors were added. */
    public SequencedSet<Floor> destinations() {
        return Collections.unmodifiableSequencedSet(destinations);
    }

    public Optional<Floor> nextDestination() {
        return Optional.ofNullable(nextDestination);
    }

    public List<Passenger> passengers() {
        return Collections.unmodifiableList(passengers);
    }

    @Override
    public String toString() {
        return "Elevator " + id;
    }
}
