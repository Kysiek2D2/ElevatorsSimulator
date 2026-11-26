package com.elevatorsimulator.strategy;

import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;
import com.elevatorsimulator.strategy.stoporder.OrderedStopStrategy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderedStopStrategyTest {

    private final OrderedStopStrategy strategy = new OrderedStopStrategy();

    @Test
    void picksTheEarliestAddedDestination() {
        Elevator elevator = new Elevator(0, 5);
        Floor eight = new Floor(8);
        Floor two = new Floor(2);
        elevator.addDestination(eight);
        elevator.addDestination(two);

        assertThat(strategy.nextStop(elevator)).contains(eight);
    }

    @Test
    void addingTheSameFloorAgainDoesNotMoveItToTheBack() {
        Elevator elevator = new Elevator(0, 5);
        Floor eight = new Floor(8);
        Floor two = new Floor(2);
        elevator.addDestination(eight);
        elevator.addDestination(two);
        elevator.addDestination(eight);

        assertThat(elevator.destinations()).containsExactly(eight, two);
    }

    @Test
    void returnsEmptyForAnIdleElevator() {
        assertThat(strategy.nextStop(new Elevator(0, 0))).isEmpty();
    }
}
