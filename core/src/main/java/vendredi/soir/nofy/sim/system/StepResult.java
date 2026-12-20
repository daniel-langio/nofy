package vendredi.soir.nofy.sim.system;

import java.util.List;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.WorldState;

public record StepResult(WorldState state, List<Event> events) {
  public StepResult {
    events = List.copyOf(events);
  }
}
