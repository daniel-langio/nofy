package vendredi.soir.nofy.sim.model;

import lombok.Builder;

/** A player or an NPC. {@code action} is the animation or clip the clients play for it. */
@Builder(toBuilder = true)
public record Actor(
    String id, ActorKind kind, Vec2 position, Facing facing, String action, String dialogueId) {}
