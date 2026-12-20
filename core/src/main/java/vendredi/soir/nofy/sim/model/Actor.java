package vendredi.soir.nofy.sim.model;

import lombok.Builder;

/**
 * A player or an NPC. {@code action} is the animation or clip the clients play for it. While {@code
 * actionTicks} is above zero the action (a jump, a push, being pushed) runs to its end and the
 * actor takes no other input; {@code drift} is how far a push moves the actor each tick.
 */
@Builder(toBuilder = true)
public record Actor(
    String id,
    ActorKind kind,
    Vec2 position,
    Facing facing,
    String action,
    String dialogueId,
    int actionTicks,
    Vec2 drift) {

  public Actor {
    drift = drift == null ? Vec2.ZERO : drift;
  }
}
