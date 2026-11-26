# Elevator Simulation

## Design approach

The objects follow **DDD (Domain-Driven Design)**: each class mirrors a part of a real, physical elevator system.

**Why?** I think this works well when building with AI: it makes AI-generated code easier to navigate, because we humans are the domain/business experts.

## Assumptions

- Each floor has an **UP** and a **DOWN** button to call an elevator.
- The destination is pressed **inside the car**, after boarding.
- **One tick** = an elevator moves one floor, or stops at a floor (loading/unloading).
- Ties are broken by the **lowest elevator ID**.
- If two passengers ask for the same floor, it is added **once**.
- An elevator stops only at floors in **its own destination list**.
- When an elevator stops at a floor, **everyone waiting on that floor boards**, whichever direction they want to go. Both floor buttons are reset.
- **Simplification:** a passenger may first ride in the wrong direction (e.g. wants to go down but boards a car still heading up). Boarding only passengers going the car's way would be a change local to the boarding step in `ElevatorController`.
- **No capacity limit.**
- A car is dispatched when a floor's call button lights up; pressing a button that is already lit dispatches nothing. A car that only drops someone off at a floor does not count as answering that floor's call.
- **Invalid calls are rejected:** floors out of range, or `start == destination`.
- **Order within a tick:** clock advances → new calls registered → `controller.step(now)`.
## Domain model

### Enums

```java
enum PassengerStatus   { WAITING, RIDING, DELIVERED }
enum ElevatorDirection { UP, DOWN, IDLE }
```

### `Clock`

| Member | Description |
|---|---|
| `private int time = 0` | Current simulation time |
| `public int tickTime()` | Increases time by 1 |
| `now()` | Returns the current time |

### `Passenger`

The equivalent of a physical person. **Why?** For analysis and comparison (e.g. wait and travel times).

| Field | Description |
|---|---|
| `int id` | Passenger ID |
| `PassengerStatus status` | `WAITING`, `RIDING`, `DELIVERED` |
| `Floor startFloor` | Where the passenger calls the elevator |
| `Floor destinationFloor` | Where the passenger wants to go |
| `int timeWhenCalledElevator` | Time of the call |
| `int timeWhenPickedUp` | Time of boarding |
| `int timeWhenReachedDestinationFloor` | Time of delivery |

### `Floor`

| Field | Description |
|---|---|
| `int id` | Floor number |
| `boolean upPressed` | UP call button lit |
| `boolean downPressed` | DOWN call button lit |

### `Elevator`

| Member | Description |
|---|---|
| `int id` | Elevator ID |
| `int currentFloor` | Floor the car is on |
| `private LinkedHashSet<Floor> destinations` | Floors this elevator should visit |
| `private Floor nextDestination` | `null` = no destination (idle) |
| `List<Passenger> passengers` | Passengers currently riding |
| `direction()` | Derived `ElevatorDirection` |
| `addDestination(Floor)` | Adds a floor to `destinations` |
| `moveOneFloor()` | Moves the car one floor toward `nextDestination` |

Suggested accessor for the nullable field:

```java
public Optional<Floor> nextDestination() {
    return Optional.ofNullable(nextDestination);
}
```

### `Building`

| Field | Description |
|---|---|
| `List<Floor> floors` | All floors |
| `List<Elevator> elevators` | All elevators |
| `List<Passenger> passengers` | All passengers |

### `ElevatorController`

The central point for managing elevators.

| Member | Description |
|---|---|
| `private final PickUpStrategy pickupStrategy` | Chooses which elevator answers a call |
| `private final StopOrderStrategy stopOrderStrategy` | Chooses each elevator's next stop |
| `Building building` | The building being controlled |
| `public void call(Passenger, int now)` | Registers a new call |
| `step(int now)` | Plans elevator destinations according to the strategies, updates passenger statuses, moves elevators |

#### `step(int now)` algorithm

1. **Assign:** for each floor with `WAITING` passengers that no elevator has in its destinations
   → `pickupStrategy.pickElevator(floor)` → `addDestination(floor)`
2. **Plan:** for each elevator: `nextDestination = stopOrderStrategy.nextStop(elevator)`
3. **Operate:** for each elevator:
    - no `nextDestination` → stay **IDLE** (do nothing)
    - `currentFloor == nextDestination.id` → **STOP** tick:
        - unload riders for this floor (`DELIVERED`, set time)
        - board everyone waiting on this floor (`RIDING`, set time)
        - add their destinations
        - reset both floor buttons
        - remove this floor from `destinations`
    - otherwise → **MOVE**: `elevator.moveOneFloor()`
### Strategies

#### `StopOrderStrategy`

```java
public interface StopOrderStrategy {
    // Picks the floor this elevator should travel to next.
    // Called by ElevatorController once per tick for every elevator;
    // the result is stored in elevator.nextDestination.
    // Returns Optional.empty() when the elevator has no destinations.
    Optional<Floor> nextStop(Elevator elevator);
}
```

Implementations: `OrderedStopStrategy` (FIFO); later `CollectiveStopStrategy`.

#### `PickUpStrategy`

Decides, for the building, which elevator to send.

```java
public interface PickUpStrategy {
    Optional<Elevator> pickElevator(Floor floor, List<Elevator> elevators);
}
```

Implementation: `NearestPickUpStrategy`.

## Tick flow

```text
Simulation.tick(p1, p2...)
├─ 1. Clock.tickTime()                          time + 1
├─ 2. ElevatorController.call(p, now)           for each new passenger
└─ 3. ElevatorController.step(now)              the algorithm
       ├─ a) assignWaitingFloors()
       ├─ b) planNextStops()
       ├─ c) operate(elevator) for each elevator
       └─ d) log.info(BuildingStateFormatter.format(...))
```

## Scenarios

Basic scenarios showing the logic flow of the algorithm.

### Scenario 1 (basic)

**Context:** building with 10 floors (numbers 0–9) and 3 elevators (IDs 0–2).
**Strategies:** `NearestPickUpStrategy` + `OrderedStopStrategy`.
**Start:** all elevators on floor 0; `Clock.time` starts at 0.

| Tick | Elevator 0 state | What happens |
|---|---|---|
| t=0 | Floor 0, destinations empty, IDLE | Nothing: no passengers |
| t=1 | Floor 0, destinations empty, IDLE | Passenger 1 calls on floor 2 (DOWN), `calledAt=1`. **ASSIGN:** all cars are 2 floors away, the tie goes to Elevator 0, `addDestination(2)`. `nextDestination = 2`. **MOVE** → floor 1 |
| t=2 | Floor 1, `nextDestination = 2` | **MOVE** → floor 2 |
| t=3 | Floor 2, `currentFloor == nextDestination` | **STOP:** board Passenger 1 (`RIDING`, `pickedUpAt=3`); they press 0, so `addDestination(0)`; reset floor 2 buttons; remove 2 from destinations |
| t=4 | Floor 2, `nextDestination = 0` | **MOVE** → floor 1 |
| t=5 | Floor 1, `nextDestination = 0` | **MOVE** → floor 0 |
| t=6 | Floor 0, `currentFloor == nextDestination` | **STOP:** unload Passenger 1 (`DELIVERED`, `deliveredAt=6`); nobody to board; remove 0 from destinations |
| t=7 | Floor 0, destinations empty, IDLE | Nothing |

## How I worked

1. Pasted the task description to an AI agent and asked for suggestions. Some were good, but they overcomplicated the problem and didn't suit me well, so I came up with a slightly different idea.
2. Prepared a more detailed description based on the agent's feedback and my own ideas, and asked the agent for feedback again.
3. The agent agreed with some parts. It rightly insisted on **two strategies** instead of the one I had first planned.
4. Then several rounds of planning feedback with the agent. The agent tended to overcomplicate things.
 