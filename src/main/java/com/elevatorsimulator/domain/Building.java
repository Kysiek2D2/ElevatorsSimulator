package com.elevatorsimulator.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The physical building: its floors, its elevators and everyone who has called an elevator.
 * It holds state only; all decisions are made by the ElevatorController.
 */
public class Building {

    private final List<Floor> floors;
    private final List<Elevator> elevators;
    private final List<Passenger> passengers = new ArrayList<>();

    public Building(int numberOfFloors, List<Elevator> elevators) {
        if (numberOfFloors < 2) {
            throw new IllegalArgumentException("A building needs at least 2 floors");
        }
        if (elevators.isEmpty()) {
            throw new IllegalArgumentException("A building needs at least 1 elevator");
        }
        if (elevators.stream().map(Elevator::id).distinct().count() != elevators.size()) {
            throw new IllegalArgumentException("Elevator ids must be unique");
        }
        elevators.forEach(e -> {
            if (e.currentFloor() < 0 || e.currentFloor() >= numberOfFloors) {
                throw new IllegalArgumentException(e + " starts outside the building: floor " + e.currentFloor());
            }
        });
        this.floors = IntStream.range(0, numberOfFloors).mapToObj(Floor::new).toList();
        this.elevators = List.copyOf(elevators);
    }

    /** Elevators get ids 0, 1, 2, ... and start at the given floors. */
    public static Building withElevatorsAt(int numberOfFloors, int... startFloors) {
        List<Elevator> elevators = IntStream.range(0, startFloors.length)
                .mapToObj(i -> new Elevator(i, startFloors[i]))
                .toList();
        return new Building(numberOfFloors, elevators);
    }

    public Floor floor(int id) {
        if (id < 0 || id >= floors.size()) {
            throw new IllegalArgumentException("Floor " + id + " does not exist (0.." + (floors.size() - 1) + ")");
        }
        return floors.get(id);
    }

    public Elevator elevator(int id) {
        return elevators.stream()
                .filter(e -> e.id() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Elevator " + id + " does not exist"));
    }

    /** True only for this building's own Floor instances. */
    public boolean contains(Floor floor) {
        return floor.id() >= 0 && floor.id() < floors.size() && floors.get(floor.id()) == floor;
    }

    public void addPassenger(Passenger passenger) {
        passengers.add(passenger);
    }

    public int numberOfFloors() {
        return floors.size();
    }

    public List<Floor> floors() {
        return floors;
    }

    public List<Elevator> elevators() {
        return elevators;
    }

    public List<Passenger> passengers() {
        return Collections.unmodifiableList(passengers);
    }
}
