package vendredi.soir.nofy.sim.effect;

import vendredi.soir.nofy.sim.model.Actor;

/**
 * An effect one entity applies to another. The initiator's position, facing and size shape what
 * happens to the target, so a push can send it away along the initiator's direction. {@code
 * intensity} is in (0, 1] and scales the effect, for instance by how deep the two entities overlap.
 */
public interface EntityToEntity {
  Actor apply(Actor initiator, Actor target, float intensity);
}
