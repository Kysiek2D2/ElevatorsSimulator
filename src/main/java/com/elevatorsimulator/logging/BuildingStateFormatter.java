package com.elevatorsimulator.logging;

import com.elevatorsimulator.domain.Building;
import com.elevatorsimulator.domain.Elevator;
import com.elevatorsimulator.domain.Floor;
import com.elevatorsimulator.domain.Passenger;
import com.elevatorsimulator.domain.PassengerStatus;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Renders the building after a tick as a readable console snapshot, for example:
 *
 * <pre>
 * ===================== t=3 =====================
 * Events:
 *   - Elevator 0 stops at floor 2 | out: [] | in: [P1(2->0)]
 * Floor | E0  E1  E2  | Call | Waiting
 *     2 | [1] .   .   |      |
 *     1 | .   .   .   |      |
 *     0 | *   [0] [0] |      |
 * Elevator 0: floor 2, IDLE, next: -, stops: [0], riders: [P1(2->0)]
 * </pre>
 *
 * [n] = elevator on this floor with n riders, * = floor in that elevator's stops,
 * ^ / v = UP / DOWN button pressed.
 */
public class BuildingStateFormatter {

    private static final String CELL = "%-4s";

    public String format(int now, Building building, List<String> events) {
        StringBuilder out = new StringBuilder();
        out.append("===================== t=").append(now).append(" =====================\n");

        out.append("Events:");
        if (events.isEmpty()) {
            out.append(" none\n");
        } else {
            out.append('\n');
            events.forEach(e -> out.append("  - ").append(e).append('\n'));
        }

        appendShaft(out, building);
        building.elevators().forEach(e -> out.append(describe(e)).append('\n'));
        out.append("Passengers: ").append(describePassengers(building.passengers()));
        return out.toString();
    }

    private void appendShaft(StringBuilder out, Building building) {
        out.append("Floor | ");
        building.elevators().forEach(e -> out.append(String.format(CELL, "E" + e.id())));
        out.append("| Call | Waiting\n");

        for (int id = building.numberOfFloors() - 1; id >= 0; id--) {
            Floor floor = building.floor(id);
            out.append(String.format("%5d | ", id));
            for (Elevator e : building.elevators()) {
                out.append(String.format(CELL, cell(e, floor)));
            }
            out.append("| ")
                    .append(floor.isUpPressed() ? '^' : ' ')
                    .append(floor.isDownPressed() ? 'v' : ' ')
                    .append("   | ")
                    .append(waitingAt(building, floor))
                    .append('\n');
        }
    }

    private String cell(Elevator elevator, Floor floor) {
        if (elevator.isAt(floor)) {
            return "[" + elevator.passengers().size() + "]";
        }
        return elevator.hasDestination(floor) ? "*" : ".";
    }

    private String waitingAt(Building building, Floor floor) {
        return building.passengers().stream()
                .filter(p -> p.isWaitingAt(floor))
                .map(Passenger::toString)
                .collect(Collectors.joining(" "));
    }

    private String describe(Elevator e) {
        String next = e.nextDestination().map(f -> String.valueOf(f.id())).orElse("-");
        String stops = e.destinations().stream().map(f -> String.valueOf(f.id())).collect(Collectors.joining(", "));
        return "Elevator " + e.id() + ": floor " + e.currentFloor() + ", " + e.direction()
                + ", next: " + next + ", stops: [" + stops + "], riders: " + e.passengers();
    }

    private String describePassengers(List<Passenger> passengers) {
        if (passengers.isEmpty()) {
            return "none";
        }
        return passengers.stream()
                .map(p -> p + " " + p.status() + timing(p))
                .collect(Collectors.joining(", "));
    }

    private String timing(Passenger p) {
        if (p.status() == PassengerStatus.DELIVERED) {
            return " (called t" + p.timeWhenCalledElevator() + ", picked up t" + p.timeWhenPickedUp()
                    + ", arrived t" + p.timeWhenReachedDestinationFloor() + ")";
        }
        return "";
    }
}
