package vendredi.soir.nofy.sim.system;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Walks players. A player in a dialogue or during a cutscene ignores Move and stands; one with no
 * Move this tick stands too. When several Moves of a player arrive in one tick, the last one wins.
 */
public class MovementSystem implements SimSystem {
  private static final float SPEED_PER_SECOND = 30f;
  private static final float STEP = SPEED_PER_SECOND / Simulation.TICKS_PER_SECOND;

  private final float minX;
  private final float minY;
  private final float maxX;
  private final float maxY;

  /** {@code bounds} is {minX, minY, maxX, maxY}. */
  public MovementSystem(float[] bounds) {
    if (bounds.length != 4) {
      throw new IllegalArgumentException("bounds is {minX, minY, maxX, maxY}");
    }
    this.minX = bounds[0];
    this.minY = bounds[1];
    this.maxX = bounds[2];
    this.maxY = bounds[3];
  }

  @Override
  public StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar) {
    Map<String, Command.Move> moveByPlayerId = new LinkedHashMap<>();
    for (Command command : commands) {
      if (command instanceof Command.Move move) {
        moveByPlayerId.put(move.playerId(), move);
      }
    }
    boolean inCutscene = state.activeCutscene().isPresent();
    WorldState current = state;
    for (Actor actor : state.actorById().values()) {
      if (actor.kind() != ActorKind.PLAYER) {
        continue;
      }
      if (actor.actionTicks() > 0) {
        continue;
      }
      boolean locked = inCutscene || state.dialogueByPlayerId().containsKey(actor.id());
      Actor updated = locked ? standing(actor) : moved(actor, moveByPlayerId.get(actor.id()));
      if (!updated.equals(actor)) {
        current = current.withActor(updated);
      }
    }
    return new StepResult(current, List.of());
  }

  private Actor standing(Actor actor) {
    return "walk".equals(actor.action()) ? actor.toBuilder().action("idle").build() : actor;
  }

  private Actor moved(Actor actor, Command.Move move) {
    if (move == null) {
      return actor.toBuilder().action("idle").build();
    }
    float dx = axis(move.dx());
    float dy = axis(move.dy());
    float length = (float) Math.hypot(dx, dy);
    if (length > 1f) {
      dx /= length;
      dy /= length;
    }
    Vec2 from = actor.position();
    Vec2 to =
        new Vec2(
            Math.max(minX, Math.min(maxX, from.x() + dx * STEP)),
            Math.max(minY, Math.min(maxY, from.y() + dy * STEP)));
    boolean walking = dx != 0f || dy != 0f;
    Facing facing = dx > 0f ? Facing.RIGHT : dx < 0f ? Facing.LEFT : actor.facing();
    return actor.toBuilder().position(to).facing(facing).action(walking ? "walk" : "idle").build();
  }

  /** A command comes from the network: a value that is not a number stands for no input. */
  private float axis(float value) {
    return Float.isFinite(value) ? Math.max(-1f, Math.min(1f, value)) : 0f;
  }
}
