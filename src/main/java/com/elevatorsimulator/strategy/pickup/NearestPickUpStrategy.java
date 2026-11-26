package com.elevatorsimulator.strategy.pickup;

import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Picks the elevator whose current floor is closest to the calling floor,
 * regardless of whether it is busy or where it is heading. Ties go to the lowest id.
 */
public class NearestPickUpStrategy implements PickUpStrategy {

    @Override
    public Optional<Elevator> pickElevator(Floor floor, List<Elevator> elevators) {
        Comparator<Elevator> byDistance = Comparator.comparingInt(e -> Math.abs(e.currentFloor() - floor.id()));
        return elevators.stream().min(byDistance.thenComparingInt(Elevator::id));
    }
}
