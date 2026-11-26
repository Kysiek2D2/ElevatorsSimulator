package com.elevatorsimulator.simulation;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.strategy.pickup.NearestPickUpStrategy;
import com.elevatorsimulator.strategy.stoporder.OrderedStopStrategy;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Runs a small demo on startup so the tick-by-tick log can be watched in the console:
 * 10 floors, 3 elevators on the ground floor, three passengers arriving over time.
 */
@Component
public class DemoScenarioRunner implements CommandLineRunner {

    @Override
    public void run(String... args) {
        Simulation sim = new Simulation(Building.withElevatorsAt(10, 0, 0, 0),
                new NearestPickUpStrategy(), new OrderedStopStrategy());

        sim.tick(sim.passenger(1, 7, 0));   // t=1
        sim.ticks(8);                       // t=2..9
        sim.tick(sim.passenger(2, 2, 0));   // t=10: elevator 0 is busy on floor 6
        sim.tick(sim.passenger(3, 0, 5));   // t=11
        sim.runUntilAllDelivered(50);
    }
}
