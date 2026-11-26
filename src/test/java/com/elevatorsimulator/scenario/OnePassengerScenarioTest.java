package com.elevatorsimulator.scenario;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.simulation.Simulation;
import com.elevatorsimulator.strategy.pickup.NearestPickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.OrderedStopStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.elevatorsimulator.domain.ElevatorDirection.DOWN;
import static com.elevatorsimulator.domain.ElevatorDirection.IDLE;
import static com.elevatorsimulator.domain.ElevatorDirection.UP;
import static com.elevatorsimulator.domain.PassengerStatus.DELIVERED;
import static com.elevatorsimulator.domain.PassengerStatus.RIDING;
import static com.elevatorsimulator.domain.PassengerStatus.WAITING;
import static org.assertj.core.api.Assertions.assertThat;

/** Scenario 1 from the design: one passenger, one short trip down. */
class OnePassengerScenarioTest {

    private final Simulation sim = new Simulation(Building.withElevatorsAt(10, 0, 0, 0),
            new NearestPickUpStrategy(), new OrderedStopStrategy());
    private final Building building = sim.building();

    @Test
    @DisplayName("A passenger on floor 2 is fetched by elevator 0 (tie-break) and taken to floor 0")
    void singlePassengerIsServedTickByTick() {
        Passenger p1 = sim.passenger(1, 2, 0);

        // t=1: P1 calls; all cars are 2 floors away, elevator 0 wins the tie and moves 0 -> 1
        sim.tick(p1);
        assertThat(p1.timeWhenCalledElevator()).isEqualTo(1);
        assertThat(building.floor(2).isDownPressed()).isTrue();
        assertThat(building.elevator(0).currentFloor()).isEqualTo(1);
        assertThat(building.elevator(0).direction()).isEqualTo(UP);
        assertThat(p1.status()).isEqualTo(WAITING);

        // t=2: moves 1 -> 2
        sim.tick();
        assertThat(building.elevator(0).currentFloor()).isEqualTo(2);

        // t=3: stop tick on floor 2 -> P1 boards and presses 0, buttons reset
        sim.tick();
        assertThat(building.elevator(0).currentFloor()).isEqualTo(2);
        assertThat(p1.status()).isEqualTo(RIDING);
        assertThat(p1.timeWhenPickedUp()).isEqualTo(3);
        assertThat(building.floor(2).isDownPressed()).isFalse();
        assertThat(building.elevator(0).destinations()).containsExactly(building.floor(0));

        // t=4, t=5: moves 2 -> 1 -> 0
        sim.tick();
        assertThat(building.elevator(0).currentFloor()).isEqualTo(1);
        assertThat(building.elevator(0).direction()).isEqualTo(DOWN);
        sim.tick();
        assertThat(building.elevator(0).currentFloor()).isZero();

        // t=6: stop tick on floor 0 -> P1 gets out
        sim.tick();
        assertThat(p1.status()).isEqualTo(DELIVERED);
        assertThat(p1.timeWhenReachedDestinationFloor()).isEqualTo(6);

        // t=7: everything idle, the other elevators never moved
        sim.tick();
        assertThat(building.elevator(0).direction()).isEqualTo(IDLE);
        assertThat(building.elevator(0).destinations()).isEmpty();
        assertThat(building.elevator(1).currentFloor()).isZero();
        assertThat(building.elevator(2).currentFloor()).isZero();
    }
}
