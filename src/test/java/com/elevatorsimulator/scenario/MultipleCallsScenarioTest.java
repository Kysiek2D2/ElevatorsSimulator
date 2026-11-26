package com.elevatorsimulator.scenario;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.simulation.Simulation;
import com.elevatorsimulator.strategy.pickup.NearestPickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.OrderedStopStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.elevatorsimulator.domain.PassengerStatus.DELIVERED;
import static com.elevatorsimulator.domain.PassengerStatus.RIDING;
import static org.assertj.core.api.Assertions.assertThat;

/** Several calls from different floors, one elevator, served first come first served. */
class MultipleCallsScenarioTest {

    private final Simulation sim = new Simulation(Building.withElevatorsAt(10, 0),
            new NearestPickUpStrategy(), new OrderedStopStrategy());
    private final Elevator elevator = sim.building().elevator(0);

    @Test
    @DisplayName("Calls are served in the order they were made (FIFO)")
    void callsAreServedInOrder() {
        Passenger p1 = sim.passenger(1, 3, 6);
        Passenger p2 = sim.passenger(2, 8, 1);

        sim.tick(p1);           // t=1: floor 3 assigned, moves 0 -> 1
        sim.tick(p2);           // t=2: floor 8 assigned to the same (only) elevator, moves 1 -> 2
        assertThat(elevator.destinations()).extracting("id").containsExactly(3, 8);

        sim.ticks(2);           // t=3 arrives at 3, t=4 stop: P1 boards and presses 6
        assertThat(p1.timeWhenPickedUp()).isEqualTo(4);
        assertThat(elevator.destinations()).extracting("id").containsExactly(8, 6);

        sim.runUntilAllDelivered(30);

        // FIFO: floor 8 was requested before floor 6, so P2 is picked up first ...
        assertThat(p2.timeWhenPickedUp()).isEqualTo(10);
        // ... then P1 is dropped at 6 on the way down, then P2 at 1.
        assertThat(p1.timeWhenReachedDestinationFloor()).isEqualTo(13);
        assertThat(p2.timeWhenReachedDestinationFloor()).isEqualTo(19);
        assertThat(p1.status()).isEqualTo(DELIVERED);
        assertThat(p2.status()).isEqualTo(DELIVERED);
    }

    @Test
    @DisplayName("Known FIFO limitation: the car drives past a rider's floor that is not first in line")
    void fifoPassesARidersFloorOnTheWay() {
        Passenger p1 = sim.passenger(1, 3, 6);
        Passenger p2 = sim.passenger(2, 8, 1);
        sim.tick(p1);
        sim.tick(p2);
        sim.ticks(5);           // t=3..7: board P1 at t=4, then 3 -> 4 -> 5 -> 6

        assertThat(elevator.currentFloor()).isEqualTo(6);
        sim.tick();             // t=8: does not stop at 6, heads on to floor 8
        assertThat(elevator.currentFloor()).isEqualTo(7);
        assertThat(p1.status()).isEqualTo(RIDING);
    }
}
