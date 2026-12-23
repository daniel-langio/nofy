package vendredi.soir.nofy.sim.system;

import java.util.ArrayList;
import java.util.List;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.effect.EntityToEntity;
import vendredi.soir.nofy.sim.effect.RadialPush;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Geysers erupt for {@link #ERUPTION_TICKS} of every {@link #PERIOD_TICKS} (action "erupt", else
 * "idle") and push away every free actor their body overlaps. The deeper the overlap, the stronger
 * the push: an actor that merely grazes the edge is nudged, one fully inside is thrown the whole
 * {@link #PUSH_DISTANCE}. Actors busy with an action, in a dialogue, or in a cutscene are left
 * alone.
 */
public class GeyserSystem implements SimSystem {
  static final int PERIOD_TICKS = 120;
  static final int ERUPTION_TICKS = 45;
  static final float PUSH_DISTANCE = 30f;

  private final EntityToEntity push = new RadialPush(PUSH_DISTANCE);

  @Override
  public StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar) {
    if (state.activeCutscene().isPresent()) {
      return new StepResult(state, List.of());
    }
    boolean erupting = state.tick() % PERIOD_TICKS < ERUPTION_TICKS;
    List<Event> events = new ArrayList<>();
    WorldState current = state;
    for (Actor geyser : state.actorById().values()) {
      if (geyser.kind() != ActorKind.GEYSER) {
        continue;
      }
      String action = erupting ? "erupt" : "idle";
      if (!action.equals(geyser.action())) {
        current = current.withActor(geyser.toBuilder().action(action).build());
      }
      if (erupting) {
        for (Actor target : state.actorById().values()) {
          Actor latest = current.actorById().get(target.id());
          float intensity = intensity(geyser, latest);
          if (intensity > 0f && free(current, latest)) {
            current = current.withActor(push.apply(geyser, latest, intensity));
            events.add(new Event.Pushed(geyser.id(), latest.id()));
          }
        }
      }
    }
    return new StepResult(current, events);
  }

  /** How much of the target's body is inside the geyser, from 0 (apart) to 1 (fully inside). */
  private float intensity(Actor geyser, Actor target) {
    if (target.kind() == ActorKind.GEYSER) {
      return 0f;
    }
    float depth =
        geyser.radius() + target.radius() - geyser.position().distanceTo(target.position());
    return Math.min(1f, Math.max(0f, depth / (2f * target.radius())));
  }

  private boolean free(WorldState state, Actor target) {
    return target.actionTicks() == 0 && !state.dialogueByPlayerId().containsKey(target.id());
  }
}
