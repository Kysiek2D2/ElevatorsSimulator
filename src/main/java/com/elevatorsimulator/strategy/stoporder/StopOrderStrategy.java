package com.elevatorsimulator.strategy.stoporder;

import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;

import java.util.Optional;

/**
 * Decides where an elevator travels next.
 * Must be a pure decision: it reads the elevator but never changes it.
 */
@FunctionalInterface
public interface StopOrderStrategy {

    /**
     * Picks the floor this elevator should travel to next.
     * Called by ElevatorController once per tick for every elevator;
     * the result is stored in elevator.nextDestination.
     *
     * @return empty when the elevator has no destinations
     */
    Optional<Floor> nextStop(Elevator elevator);
}
