package com.elevatorsimulator.strategy;

import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;
import com.elevatorsimulator.strategy.pickup.NearestPickUpStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NearestPickUpStrategyTest {

    private final NearestPickUpStrategy strategy = new NearestPickUpStrategy();

    @Test
    void picksTheClosestElevator() {
        List<Elevator> elevators = List.of(new Elevator(0, 0), new Elevator(1, 6), new Elevator(2, 9));

        assertThat(strategy.pickElevator(new Floor(5), elevators)).map(Elevator::id).contains(1);
    }

    @Test
    void breaksTiesByLowestId() {
        List<Elevator> elevators = List.of(new Elevator(2, 3), new Elevator(1, 7));

        assertThat(strategy.pickElevator(new Floor(5), elevators)).map(Elevator::id).contains(1);
    }

    @Test
    void returnsEmptyWithoutElevators() {
        assertThat(strategy.pickElevator(new Floor(5), List.of())).isEmpty();
    }
}
