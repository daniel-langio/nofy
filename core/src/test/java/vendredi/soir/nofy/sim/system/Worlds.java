package vendredi.soir.nofy.sim.system;

import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

/** Builds small worlds for the system tests. */
final class Worlds {
  private Worlds() {}

  static Actor player(String id, float x, float y) {
    return Actor.builder()
        .id(id)
        .kind(ActorKind.PLAYER)
        .position(new Vec2(x, y))
        .facing(Facing.RIGHT)
        .action("idle")
        .build();
  }

  static Actor npc(String id, float x, float y, String dialogueId) {
    return Actor.builder()
        .id(id)
        .kind(ActorKind.NPC)
        .position(new Vec2(x, y))
        .facing(Facing.LEFT)
        .action("idle")
        .dialogueId(dialogueId)
        .build();
  }

  static WorldState with(Actor... actors) {
    WorldState state = WorldState.empty();
    for (Actor actor : actors) {
      state = state.withActor(actor);
    }
    return state;
  }
}
