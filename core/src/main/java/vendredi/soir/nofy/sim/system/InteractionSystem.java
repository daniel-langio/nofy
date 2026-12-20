package vendredi.soir.nofy.sim.system;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Turns a player's Interact into Interacted with the nearest NPC that has a dialogue within reach.
 * It is ignored during a cutscene and while the player is already in a dialogue, where Interact
 * advances the dialogue instead.
 */
public class InteractionSystem implements SimSystem {
  private static final float REACH = 20f;

  @Override
  public StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar) {
    List<Event> events = new ArrayList<>();
    if (state.activeCutscene().isEmpty()) {
      Set<String> handledPlayerIds = new HashSet<>();
      for (Command command : commands) {
        if (command instanceof Command.Interact interact
            && handledPlayerIds.add(interact.playerId())) {
          interact(state, interact.playerId()).ifPresent(events::add);
        }
      }
    }
    return new StepResult(state, events);
  }

  private Optional<Event> interact(WorldState state, String playerId) {
    Actor player = state.actorById().get(playerId);
    if (player == null
        || player.kind() != ActorKind.PLAYER
        || state.dialogueByPlayerId().containsKey(playerId)) {
      return Optional.empty();
    }
    return state.actorById().values().stream()
        .filter(actor -> actor.kind() == ActorKind.NPC && actor.dialogueId() != null)
        .filter(npc -> npc.position().distanceTo(player.position()) <= REACH)
        .min(
            Comparator.comparingDouble((Actor npc) -> npc.position().distanceTo(player.position()))
                .thenComparing(Actor::id))
        .map(npc -> new Event.Interacted(playerId, npc.id()));
  }
}
