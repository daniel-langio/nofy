package vendredi.soir.nofy.sim.effect;

import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.Vec2;

/** A push straight away from the initiator's centre; a target on the centre goes up. */
public record RadialPush(float distance) implements Push {
  private static final Vec2 UP = new Vec2(0f, 1f);

  @Override
  public Vec2 direction(Actor initiator, Actor target) {
    Vec2 away = target.position().minus(initiator.position()).normalized();
    return away.equals(Vec2.ZERO) ? UP : away;
  }
}
