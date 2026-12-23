package vendredi.soir.nofy.sim.effect;

import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.Vec2;

/** Shoves the target a distance along the direction the initiator gives, playing "pushed". */
public sealed interface Push extends EntityToEntity permits FacingPush, RadialPush {
  int PUSHED_TICKS = 40;
  int DRIFT_TICKS = 10;

  float distance();

  /** The unit direction the target is sent in. */
  Vec2 direction(Actor initiator, Actor target);

  @Override
  default Actor apply(Actor initiator, Actor target, float intensity) {
    Vec2 offset = direction(initiator, target).scaled(distance() * intensity);
    return target.toBuilder()
        .action("pushed")
        .actionTicks(PUSHED_TICKS)
        .drift(offset.scaled(1f / DRIFT_TICKS))
        .build();
  }
}
