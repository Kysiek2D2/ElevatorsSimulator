Objects are like DDD (Domain-Driven Development). So objects reflect the physical Elevators behaviour.
Why? I believe it's good way to work with the AI, it helps to navigate through AI generated code better (since we humans are domain/business experts).

Assumptions:
* Each floor has a 'down' or 'up' button to call an elevator.
* The destination is pressed inside the car, after boarding.
* One tick = an elevator moves one floor, or stops at a floor (loading/unloading).
* Ties are broken by lowest elevator ID.
* If two passengers ask for the same floor, it's added once. 
* An elevator stops only at floors in its own destination list.
* When an elevator stops at a floor, everyone waiting on that floor boards,
  regardless of the direction they want to go. Both floor buttons are reset. 
* Simplification: a passenger may first ride in the wrong direction (e.g. wants to go down but boards a car still heading up). 
 Boarding only passengers going the car's way would be a change local to the boarding step in ElevatorController.
* No capacity limit.
* A car is dispatched when a floor's call button lights up; pressing an already-lit button dispatches nothing. A car that only drops someone off at a floor does not count as answering its call.
* Invalid calls are rejected: floors out of range, or start == destination.
* Within a tick: clock advances → new calls registered → controller.step(now).

=== Objects ===
enum PassengerStatus { WAITING, RIDING, DELIVERED }
======================================================================================
enum ElevatorDirection { UP, DOWN, IDLE }
======================================================================================
public class Clock
# private int time = 0;
$ public int tickTime(): increase time by 1
$ now()
======================================================================================
public Passenger //an equivalent of a physical person, why? for the purpose of analysis and comparision
# int ID
# PassengerStatus status //{ WAITING, RIDING, DELIVERED }
# Floor startFloor
# Floor destinationFloor
# int timeWhenCalledElevator
# int timeWhenPickedUp
# int timeWhenReachedDestinationFloor
======================================================================================
public class Floor
# int ID
# boolean upPressed
# boolean downPressed
======================================================================================
public class Elevator
# int ID
# int currentFloor;
# private LinkedHashSet<Floor> destinations //this is the collection that holds a Floors that elevator should visit.
# private Floor nextDestination 
   // null = no destination (idle) 
   //public Optional<Floor> nextDestination() { return Optional.ofNullable(nextDestination); }
# List<Passenger> passengers
$ direction() //derived into ElevatorDirection
$ addDestination(Floor)
$ moveOneFloor() //move elevator one floor toward nextDestination.

======================================================================================
public class Building
# List<Floor> floors
# List<Elevator> elevators
# List<Passenger> passengers
======================================================================================
public class ElevatorController: central point for managing elevators
# private final PickUpStrategy pickupStrategy
# private final StopOrderStrategy stopOrderStrategy
$ public void call(Passenger, int now)
# Building building
# step(int now): calculate elevators destinations to pick up or unload passengers accorging to strategies. Change Passenger statuses, move elevators etc.
How step(int now) works (algorythm):
1. Assign: for each floor with WAITING passengers that no elevator has in destinations
           → pickupStrategy.pickElevator(floor) → addDestination(floor)
2. Per elevator: nextDestination = stopOrderStrategy.nextStop(elevator)
3. Per elevator:
     if no nextDestination → stay IDLE (do nothing)
     else if currentFloor == nextDestination.id → STOP tick:
         unload riders for this floor (DELIVERED, set time)
         board everyone waiting on this floor (RIDING, set time)
         add their destinations
         reset both floor buttons
         remove this floor from destinations
     else → MOVE: elevator.moveOneFloor()
======================================================================================
public interface StopOrderStrategy
  + Optional<Floor> nextStop(Elevator elevator)
    // Picks the floor this elevator should travel to next.
    // Called by ElevatorController once per tick for every elevator;
    // the result is stored in elevator.nextDestination.
    // Returns Optional.empty() when the elevator has no destinations.
  impl: OrderedStopStrategy (FIFO); later CollectiveStopStrategy
======================================================================================
public interface PickUpStrategy: it's for building, which elevator to pick
  + Optional<Elevator> pickElevator(Floor floor, List<Elevator> elevators)
  impl: NearestPickUpStrategy


=== Scenarios ===
Here I write bunch of basic scenarios, showing the logic flow of the algorythm.

= Scenario 1 (BASIC one) =
Context: Building with 10 floors (floorNumber from 0 to 9) and 3 elevators (ID from 0 to 2).
Strategy: NearestPickUpStrategy + OrderedStopStrategy.
All elevators start at floor with floorNumber==0;
Clock.time starts at value 0;
Flow:
Tick	|	Elevator state	|	What happens
t=0	|	on floor 0, destinations empty, IDLE	|	nothing: no passengers
t=1	|	on floor 0, destinations empty, IDLE	|	Passenger 1 calls on floor 2 (DOWN), calledAt=1. ASSIGN: all cars are 2 floors away, the tie goes to Elevator 0, addDestination(2). nextDestination = 2. MOVE → floor 1
t=2	|	on floor 1, nextDestination = 2	|	MOVE → floor 2
t=3	|	on floor 2, currentFloor == nextDestination	|	STOP: board Passenger 1 (RIDING, pickedUpAt=3), they press 0 so addDestination(0), reset floor 2 buttons, remove 2 from destinations
t=4	|	on floor 2, nextDestination = 0	|	MOVE → floor 1
t=5	|	on floor 1, nextDestination = 0	|	MOVE → floor 0
t=6	|	on floor 0, currentFloor == nextDestination	|	STOP: unload Passenger 1 (DELIVERED, deliveredAt=6), nobody to board, remove 0 from destinations
t=7	|	on floor 0, destinations empty, IDLE	|	nothing


====== HOW I WORKED? ===
1. Paste task description to agent, request to make suggestions.
# some suggestions were good, but complicated problem too much, and were not well suited for me. I've come up with some bit different idea.
2. I prepared more detailed description, basing on agent's feedback and my own ideas. Again, asked agent for a feedback.
3. Agent agreed on some parts. He well insisted on having two strategies instead of one that I initially planned.
4. Then several loops on planning feedback from Agent. Agent tended to overcomplicate things.

==== 'tick' flow ====
Simulation.tick(p1, p2...)
├─ 1. Clock.tickTime()                          time + 1
├─ 2. ElevatorController.call(p, now)           for each new passenger
└─ 3. ElevatorController.step(now)              the algorithm
       ├─ a) assignWaitingFloors()
       ├─ b) planNextStops()
       ├─ c) operate(elevator) for each elevator
       └─ d) log.info(BuildingStateFormatter.format(...))