package com.elevatorsimulator.control;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.logging.BuildingStateFormatter;
import com.elevatorsimulator.strategy.pickup.PickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.StopOrderStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.SequencedSet;

/**
 * Central point for managing the elevators. All decisions live here, delegated to two
 * swappable strategies: which elevator answers a floor, and where each elevator goes next.
 */
public class ElevatorController {

    private static final Logger log = LoggerFactory.getLogger(ElevatorController.class);

    private final Building building;
    private final PickUpStrategy pickUpStrategy;
    private final StopOrderStrategy stopOrderStrategy;
    private final BuildingStateFormatter formatter = new BuildingStateFormatter();
    // Floors whose call button lit up but no elevator has been sent yet, in the order they were pressed.
    private final SequencedSet<Floor> unansweredCalls = new LinkedHashSet<>();

    public ElevatorController(Building building, PickUpStrategy pickUpStrategy, StopOrderStrategy stopOrderStrategy) {
        this.building = Objects.requireNonNull(building);
        this.pickUpStrategy = Objects.requireNonNull(pickUpStrategy);
        this.stopOrderStrategy = Objects.requireNonNull(stopOrderStrategy);
    }

    /** A passenger arrives at their start floor and presses UP or DOWN. */
    public void call(Passenger passenger, int now) {
        Floor start = passenger.startFloor();
        Floor destination = passenger.destinationFloor();
        if (!building.contains(start) || !building.contains(destination)) {
            throw new IllegalArgumentException(passenger + " uses a floor that is not part of this building");
        }
        if (start == destination) {
            throw new IllegalArgumentException(passenger + " is already on the destination floor");
        }
        if (building.passengers().contains(passenger)) {
            throw new IllegalArgumentException(passenger + " has already called an elevator");
        }

        passenger.calledElevator(now);
        boolean goingUp = destination.id() > start.id();
        boolean alreadyLit = goingUp ? start.isUpPressed() : start.isDownPressed();
        if (goingUp) {
            start.pressUp();
        } else {
            start.pressDown();
        }
        if (!alreadyLit) {
            unansweredCalls.add(start); // a lit button means a car is already on its way
        }
        building.addPassenger(passenger);
        log.info("t={} | {} presses {} on floor {}{}", now, passenger, goingUp ? "UP" : "DOWN", start.id(),
                alreadyLit ? " (already lit)" : "");
    }

    /** Advances every elevator by one tick. */
    public void step(int now) {
        List<String> events = new ArrayList<>();
        assignWaitingFloors(events);
        planNextStops();
        for (Elevator elevator : building.elevators()) {
            operate(elevator, now, events);
        }
        log.info("\n{}", formatter.format(now, building, events));
    }

    /**
     * 1. Each unanswered call gets an elevator from the pick-up strategy. A floor that is only
     * some rider's drop-off does not count as answered; the strategy decides who comes.
     */
    private void assignWaitingFloors(List<String> events) {
        for (Floor floor : List.copyOf(unansweredCalls)) {
            Optional<Elevator> picked = pickUpStrategy.pickElevator(floor, building.elevators());
            if (picked.isEmpty()) {
                events.add(floor + ": no elevator available, will retry next tick");
                continue;
            }
            Elevator elevator = picked.get();
            events.add(floor + " call assigned to " + elevator
                    + (elevator.hasDestination(floor) ? " (already stopping there)" : ""));
            elevator.addDestination(floor);
            unansweredCalls.remove(floor);
        }
    }

    /** 2. Each elevator gets its next destination from the stop-order strategy. */
    private void planNextStops() {
        for (Elevator elevator : building.elevators()) {
            elevator.setNextDestination(stopOrderStrategy.nextStop(elevator).orElse(null));
        }
    }

    /** 3. Each elevator stays idle, stops at its destination, or moves one floor. */
    private void operate(Elevator elevator, int now, List<String> events) {
        Optional<Floor> next = elevator.nextDestination();
        if (next.isEmpty()) {
            return;
        }
        Floor target = next.get();
        if (elevator.isAt(target)) {
            stopAt(elevator, target, now, events);
        } else {
            int from = elevator.currentFloor();
            elevator.moveOneFloor();
            events.add(elevator + " moves " + from + " -> " + elevator.currentFloor());
        }
    }

    private void stopAt(Elevator elevator, Floor floor, int now, List<String> events) {
        List<Passenger> leaving = elevator.unloadAt(floor);
        leaving.forEach(p -> p.delivered(now));

        List<Passenger> boarding = building.passengers().stream()
                .filter(p -> p.isWaitingAt(floor))
                .toList();
        for (Passenger p : boarding) {
            p.pickedUp(now);
            elevator.board(p);
            elevator.addDestination(p.destinationFloor()); // pressed inside the car
        }

        floor.resetButtons();
        unansweredCalls.remove(floor); // everyone waiting here is now on board
        elevator.removeDestination(floor);
        events.add(elevator + " stops at floor " + floor.id() + " | out: " + leaving + " | in: " + boarding);
    }
}
