package vendredi.soir.nofy.sim.effect;

import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;

/** A push in the direction the initiator faces. */
public record FacingPush(float distance) implements Push {
  @Override
  public Vec2 direction(Actor initiator, Actor target) {
    return new Vec2(initiator.facing() == Facing.RIGHT ? 1f : -1f, 0f);
  }
}
