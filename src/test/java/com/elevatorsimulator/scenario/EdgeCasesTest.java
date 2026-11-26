package com.elevatorsimulator.scenario;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.simulation.Simulation;
import com.elevatorsimulator.strategy.pickup.NearestPickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.OrderedStopStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.elevatorsimulator.domain.PassengerStatus.DELIVERED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EdgeCasesTest {

    private static Simulation simulation(int floors, int... elevatorStartFloors) {
        return new Simulation(Building.withElevatorsAt(floors, elevatorStartFloors),
                new NearestPickUpStrategy(), new OrderedStopStrategy());
    }

    @Test
    @DisplayName("An idle elevator already on the calling floor lets the passenger in on the same tick")
    void idleElevatorOnCallingFloor() {
        Simulation sim = simulation(10, 4);
        Passenger p1 = sim.passenger(1, 4, 0);

        sim.tick(p1);           // t=1: assigned at distance 0, stop tick right away

        assertThat(sim.building().elevator(0).currentFloor()).isEqualTo(4);
        assertThat(p1.timeWhenPickedUp()).isEqualTo(1);
        sim.runUntilAllDelivered(10);
        assertThat(p1.timeWhenReachedDestinationFloor()).isEqualTo(6);
    }

    @Test
    @DisplayName("Two people on one floor going opposite ways: one car is sent and takes both")
    void twoPassengersSameFloorOneElevatorSent() {
        Simulation sim = simulation(10, 0, 0);
        Passenger goingUp = sim.passenger(1, 3, 6);
        Passenger goingDown = sim.passenger(2, 3, 1);

        sim.tick(goingUp, goingDown);
        sim.runUntilAllDelivered(30);

        assertThat(goingUp.timeWhenPickedUp()).isEqualTo(4);
        assertThat(goingDown.timeWhenPickedUp()).isEqualTo(4);
        // Documented simplification: the DOWN passenger rides up to 6 first.
        assertThat(goingUp.timeWhenReachedDestinationFloor()).isEqualTo(8);
        assertThat(goingDown.timeWhenReachedDestinationFloor()).isEqualTo(14);
        assertThat(sim.building().elevator(1).currentFloor()).isZero();
    }

    @Test
    @DisplayName("A drop-off does not answer a call: an idle car on the calling floor is used right away")
    void dropOffStopDoesNotBlockANearerIdleElevator() {
        Simulation sim = simulation(10, 3, 0);
        Passenger rider = sim.passenger(1, 3, 0);
        Passenger waiting = sim.passenger(2, 0, 5);

        sim.tick(rider);        // t=1: elevator 0 is on floor 3, rider boards and presses 0
        sim.tick(waiting);      // t=2: floor 0 is only a drop-off for elevator 0;
                                //      idle elevator 1 stands on floor 0 and takes the call

        assertThat(sim.building().elevator(1).passengers()).containsExactly(waiting);
        assertThat(waiting.timeWhenPickedUp()).isEqualTo(2);
        sim.runUntilAllDelivered(20);
        assertThat(rider.timeWhenReachedDestinationFloor()).isEqualTo(5);
        assertThat(waiting.timeWhenReachedDestinationFloor()).isEqualTo(8);
    }

    @Test
    @DisplayName("Pressing a call button that is already lit sends no extra elevator")
    void alreadyLitButtonSendsNoSecondElevator() {
        Simulation sim = simulation(10, 0, 9);
        Passenger first = sim.passenger(1, 5, 9);
        Passenger second = sim.passenger(2, 5, 8);

        sim.tick(first);        // t=1: UP lights on floor 5, elevator 1 (4 floors away) is sent
        sim.tick(second);       // t=2: UP is already lit -> nobody else is sent

        assertThat(sim.building().elevator(0).destinations()).isEmpty();
        sim.runUntilAllDelivered(20);
        assertThat(first.timeWhenPickedUp()).isEqualTo(5);
        assertThat(second.timeWhenPickedUp()).isEqualTo(5);
        assertThat(second.status()).isEqualTo(DELIVERED);
        assertThat(sim.building().elevator(0).currentFloor()).isZero();
    }

    @Test
    @DisplayName("Invalid calls are rejected")
    void invalidCallsAreRejected() {
        Simulation sim = simulation(10, 0);
        Simulation otherBuilding = simulation(10, 0);

        assertThatThrownBy(() -> sim.passenger(1, 10, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> sim.tick(sim.passenger(2, 3, 3)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> sim.tick(otherBuilding.passenger(3, 1, 2)))
                .isInstanceOf(IllegalArgumentException.class);

        Passenger p4 = sim.passenger(4, 1, 2);
        sim.tick(p4);
        assertThatThrownBy(() -> sim.tick(p4))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
