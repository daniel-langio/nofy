package vendredi.soir.nofy.sim.system;

import java.util.List;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * One concern of a tick. {@code eventsSoFar} are what earlier systems emitted this tick; the result
 * carries only this system's own new events.
 */
public interface SimSystem {
  StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar);
}
