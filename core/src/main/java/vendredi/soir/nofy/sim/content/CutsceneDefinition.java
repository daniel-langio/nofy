package vendredi.soir.nofy.sim.content;

import java.util.List;
import vendredi.soir.nofy.sim.model.Facing;

/** Steps run one after another on the host; clients only see the resulting state and events. */
public record CutsceneDefinition(String id, List<Step> steps) {
  public CutsceneDefinition {
    steps = List.copyOf(steps);
  }

  public sealed interface Step {
    /** Walks the actor to a point at the given speed (world units per second). */
    record MoveTo(String actorId, float x, float y, float speed) implements Step {}

    /** Shows a line to everyone for the given number of ticks. */
    record Say(String actorId, String text, int ticks) implements Step {}

    record Wait(int ticks) implements Step {}

    record Face(String actorId, Facing facing) implements Step {}

    /** Sets the actor's action (a clip or animation) and holds for the given number of ticks. */
    record Play(String actorId, String action, int ticks) implements Step {}

    record Do(Effect effect) implements Step {}
  }
}
