package vendredi.soir.nofy.sim.system;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.effect.EntityToEntity;
import vendredi.soir.nofy.sim.effect.FacingPush;
import vendredi.soir.nofy.sim.effect.Push;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Jumps and pushes. A free player starts one with a command and stays in it for the length of its
 * clip. The push lands when the arms reach full extension: the nearest actor whose body is within
 * {@link #PUSH_REACH} of the pusher's body, in front of it, inside a 60 degree cone each side, is
 * shoved away and plays "pushed". Nothing happens during a cutscene, and an actor in a dialogue can
 * neither act nor be pushed.
 */
public class ActionSystem implements SimSystem {
  static final int JUMP_TICKS = 44;
  static final int PUSH_TICKS = 30;
  static final int PUSH_LANDS_AFTER_TICKS = 10;
  static final int PUSHED_TICKS = Push.PUSHED_TICKS;
  static final int DRIFT_TICKS = Push.DRIFT_TICKS;
  static final float PUSH_REACH = 8f;
  static final float PUSH_DISTANCE = 16f;
  private static final float CONE_TANGENT = (float) Math.tan(Math.toRadians(60));

  private final EntityToEntity push = new FacingPush(PUSH_DISTANCE);
  private final float minX;
  private final float minY;
  private final float maxX;
  private final float maxY;

  /** bounds is {minX, minY, maxX, maxY}, the same area the movement system keeps players in. */
  public ActionSystem(float[] bounds) {
    this.minX = bounds[0];
    this.minY = bounds[1];
    this.maxX = bounds[2];
    this.maxY = bounds[3];
  }

  @Override
  public StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar) {
    if (state.activeCutscene().isPresent()) {
      return new StepResult(state, List.of());
    }
    List<Event> events = new ArrayList<>();
    List<Event.Pushed> landings = landings(state);
    WorldState current = state;
    for (Actor actor : state.actorById().values()) {
      if (actor.actionTicks() > 0) {
        current = current.withActor(advance(actor));
      }
    }
    for (Event.Pushed landing : landings) {
      current = shove(current, landing);
      events.add(landing);
    }
    Set<String> started = new LinkedHashSet<>();
    for (Command command : commands) {
      if ((command instanceof Command.Jump || command instanceof Command.Push)
          && started.add(command.playerId())) {
        current = start(current, command);
      }
    }
    return new StepResult(current, events);
  }

  private WorldState start(WorldState state, Command command) {
    Actor actor = state.actorById().get(command.playerId());
    if (actor == null
        || actor.kind() != ActorKind.PLAYER
        || actor.actionTicks() > 0
        || state.dialogueByPlayerId().containsKey(actor.id())) {
      return state;
    }
    boolean jump = command instanceof Command.Jump;
    return state.withActor(
        actor.toBuilder()
            .action(jump ? "jump" : "push")
            .actionTicks(jump ? JUMP_TICKS : PUSH_TICKS)
            .build());
  }

  private Actor advance(Actor actor) {
    int remaining = actor.actionTicks() - 1;
    Vec2 position = actor.position();
    if ("pushed".equals(actor.action()) && remaining >= PUSHED_TICKS - DRIFT_TICKS) {
      position = clamp(position.plus(actor.drift()));
    }
    if (remaining == 0) {
      return actor.toBuilder()
          .position(position)
          .action("idle")
          .actionTicks(0)
          .drift(Vec2.ZERO)
          .build();
    }
    return actor.toBuilder().position(position).actionTicks(remaining).build();
  }

  private List<Event.Pushed> landings(WorldState state) {
    List<Event.Pushed> landings = new ArrayList<>();
    for (Actor pusher : state.actorById().values()) {
      if ("push".equals(pusher.action())
          && pusher.actionTicks() == PUSH_TICKS - PUSH_LANDS_AFTER_TICKS + 1) {
        nearestInFront(state, pusher)
            .ifPresent(target -> landings.add(new Event.Pushed(pusher.id(), target.id())));
      }
    }
    return landings;
  }

  private WorldState shove(WorldState state, Event.Pushed landing) {
    Actor pusher = state.actorById().get(landing.pusherId());
    Actor target = state.actorById().get(landing.targetId());
    return state.withActor(push.apply(pusher, target, 1f));
  }

  private Optional<Actor> nearestInFront(WorldState state, Actor pusher) {
    float direction = pusher.facing() == Facing.RIGHT ? 1f : -1f;
    return state.actorById().values().stream()
        .filter(other -> !other.id().equals(pusher.id()))
        .filter(other -> other.kind() != ActorKind.GEYSER)
        .filter(other -> !state.dialogueByPlayerId().containsKey(other.id()))
        .filter(
            other -> {
              float dx = (other.position().x() - pusher.position().x()) * direction;
              float dy = Math.abs(other.position().y() - pusher.position().y());
              return dx > 0f
                  && dy <= dx * CONE_TANGENT
                  && pusher.position().distanceTo(other.position())
                          - pusher.radius()
                          - other.radius()
                      <= PUSH_REACH;
            })
        .min(
            Comparator.comparingDouble(
                    (Actor other) -> pusher.position().distanceTo(other.position()))
                .thenComparing(Actor::id));
  }

  private Vec2 clamp(Vec2 position) {
    return new Vec2(
        Math.max(minX, Math.min(maxX, position.x())), Math.max(minY, Math.min(maxY, position.y())));
  }
}
