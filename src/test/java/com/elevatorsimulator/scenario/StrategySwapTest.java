package com.elevatorsimulator.scenario;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.simulation.Simulation;
import com.elevatorsimulator.strategy.pickup.NearestPickUpStrategy;
import com.elevatorsimulator.strategy.pickup.PickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.OrderedStopStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Comparator;

import static org.assertj.core.api.Assertions.assertThat;

/** The same building and the same call, run with two different pick-up strategies. */
class StrategySwapTest {

    /** Test-only rule, to show a strategy is a one-class (here: one-lambda) change. */
    private static final PickUpStrategy HIGHEST_ID =
            (floor, elevators) -> elevators.stream().max(Comparator.comparingInt(Elevator::id));

    @Test
    @DisplayName("Swapping the pick-up strategy changes which elevator serves, nothing else")
    void sameBuildingDifferentPickUpStrategy() {
        Simulation nearest = new Simulation(Building.withElevatorsAt(10, 0, 0, 0),
                new NearestPickUpStrategy(), new OrderedStopStrategy());
        Simulation highestId = new Simulation(Building.withElevatorsAt(10, 0, 0, 0),
                HIGHEST_ID, new OrderedStopStrategy());

        Passenger a = nearest.passenger(1, 4, 0);
        Passenger b = highestId.passenger(1, 4, 0);
        nearest.tick(a);
        highestId.tick(b);

        assertThat(nearest.building().elevator(0).currentFloor()).isEqualTo(1);
        assertThat(highestId.building().elevator(2).currentFloor()).isEqualTo(1);

        nearest.runUntilAllDelivered(20);
        highestId.runUntilAllDelivered(20);
        assertThat(a.timeWhenReachedDestinationFloor()).isEqualTo(b.timeWhenReachedDestinationFloor());
    }
}
