package com.elevatorsimulator.strategy.pickup;

import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;

import java.util.List;
import java.util.Optional;

/**
 * Decides which elevator answers a call from a floor.
 * Must be a pure decision: it reads the elevators but never changes them.
 */
@FunctionalInterface
public interface PickUpStrategy {

    /**
     * @return the elevator that should serve the floor, or empty when none is available
     *         (the controller then retries on the next tick)
     */
    Optional<Elevator> pickElevator(Floor floor, List<Elevator> elevators);
}
