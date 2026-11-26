package com.elevatorsimulator.scenario;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.simulation.Simulation;
import com.elevatorsimulator.strategy.pickup.NearestPickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.OrderedStopStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Several elevators: the scheduler picks the one that makes sense (the nearest). */
class MultipleElevatorsScenarioTest {

    @Test
    @DisplayName("The nearest elevator answers; the others stay where they are")
    void nearestElevatorAnswers() {
        Simulation sim = new Simulation(Building.withElevatorsAt(10, 0, 5, 9),
                new NearestPickUpStrategy(), new OrderedStopStrategy());
        Building building = sim.building();
        Passenger p1 = sim.passenger(1, 8, 0);

        sim.tick(p1);           // t=1: distances 8, 3, 1 -> elevator 2 moves 9 -> 8
        assertThat(building.elevator(2).currentFloor()).isEqualTo(8);

        sim.tick();             // t=2: stop on floor 8, P1 boards elevator 2
        assertThat(building.elevator(2).passengers()).containsExactly(p1);

        sim.runUntilAllDelivered(20);
        assertThat(building.elevator(0).currentFloor()).isZero();
        assertThat(building.elevator(1).currentFloor()).isEqualTo(5);
    }

    @Test
    @DisplayName("A busy elevator farther away loses to a nearer idle one")
    void idleNearbyElevatorBeatsBusyElevator() {
        Simulation sim = new Simulation(Building.withElevatorsAt(10, 0, 0, 0),
                new NearestPickUpStrategy(), new OrderedStopStrategy());
        Building building = sim.building();
        Passenger p1 = sim.passenger(1, 7, 0);
        Passenger p2 = sim.passenger(2, 2, 0);

        sim.tick(p1);           // t=1: elevator 0 is sent to floor 7
        sim.ticks(8);           // t=2..9: arrives at 7, P1 boards at t=8, heads down to 6
        assertThat(building.elevator(0).currentFloor()).isEqualTo(6);

        // t=10: P2 calls from floor 2. Elevator 0 is 4 floors away, elevators 1 and 2 are 2 away.
        sim.tick(p2);
        assertThat(building.elevator(1).destinations()).contains(building.floor(2));
        assertThat(building.elevator(0).destinations()).doesNotContain(building.floor(2));

        sim.runUntilAllDelivered(20);
        assertThat(p1.timeWhenPickedUp()).isEqualTo(8);
        assertThat(p1.timeWhenReachedDestinationFloor()).isEqualTo(16);
        assertThat(p2.timeWhenPickedUp()).isEqualTo(12);
        assertThat(p2.timeWhenReachedDestinationFloor()).isEqualTo(15);
        assertThat(building.elevator(2).currentFloor()).isZero();
    }
}
