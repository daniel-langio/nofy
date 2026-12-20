package vendredi.soir.nofy.sim.system;

import java.util.ArrayList;
import java.util.List;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.WorldState;

/** A tick: the systems in order, then the tick counter. Pure: no clock, no randomness. */
public class Simulation {
  public static final int TICKS_PER_SECOND = 30;

  private final List<SimSystem> systems;

  public Simulation(List<SimSystem> systems) {
    this.systems = List.copyOf(systems);
  }

  public StepResult step(WorldState state, List<Command> commands) {
    List<Event> events = new ArrayList<>();
    WorldState current = state;
    for (SimSystem system : systems) {
      StepResult result = system.step(current, commands, List.copyOf(events));
      current = result.state();
      events.addAll(result.events());
    }
    return new StepResult(current.toBuilder().tick(state.tick() + 1).build(), events);
  }
}
