package com.elevatorsimulator.strategy.stoporder;

import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;

import java.util.Optional;

/**
 * First come, first served: the elevator always travels to the destination that was
 * added earliest. Simple and starvation-free, but it passes floors it will visit later
 * (e.g. drives through floor 6 to reach 8, then comes back to 6).
 */
public class OrderedStopStrategy implements StopOrderStrategy {

    @Override
    public Optional<Floor> nextStop(Elevator elevator) {
        return elevator.destinations().stream().findFirst();
    }
}
