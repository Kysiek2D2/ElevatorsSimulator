package com.elevatorsimulator.simulation;

import com.elevatorsimulator.control.ElevatorController;
import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Clock;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.domain.PassengerStatus;
import com.elevatorsimulator.strategy.pickup.PickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.StopOrderStrategy;

/**
 * Drives the simulation deterministically. Within a tick:
 * clock advances, then new calls are registered, then controller.step(now).
 */
public class Simulation {

    private final Building building;
    private final Clock clock = new Clock();
    private final ElevatorController controller;

    public Simulation(Building building, PickUpStrategy pickUpStrategy, StopOrderStrategy stopOrderStrategy) {
        this.building = building;
        this.controller = new ElevatorController(building, pickUpStrategy, stopOrderStrategy);
    }

    /** Creates a passenger using this building's floors. They have not called an elevator yet. */
    public Passenger passenger(int id, int fromFloor, int toFloor) {
        return new Passenger(id, building.floor(fromFloor), building.floor(toFloor));
    }

    /** Runs one tick; the given passengers call an elevator at the start of it. */
    public int tick(Passenger... newCalls) {
        int now = clock.tickTime();
        for (Passenger passenger : newCalls) {
            controller.call(passenger, now);
        }
        controller.step(now);
        return now;
    }

    public void ticks(int count) {
        for (int i = 0; i < count; i++) {
            tick();
        }
    }

    /** Ticks until everyone is delivered; fails if that takes longer than maxTicks. */
    public int runUntilAllDelivered(int maxTicks) {
        int limit = clock.now() + maxTicks;
        while (!allDelivered()) {
            if (clock.now() >= limit) {
                throw new IllegalStateException("Not everyone was delivered within " + maxTicks + " ticks");
            }
            tick();
        }
        return clock.now();
    }

    public boolean allDelivered() {
        return building.passengers().stream().allMatch(p -> p.status() == PassengerStatus.DELIVERED);
    }

    public Building building() {
        return building;
    }

    public Clock clock() {
        return clock;
    }
}
