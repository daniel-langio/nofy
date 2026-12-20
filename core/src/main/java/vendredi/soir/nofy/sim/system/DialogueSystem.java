package vendredi.soir.nofy.sim.system;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.DialogueDefinition;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.DialogueSession;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Runs the dialogues of every player, each in its own session. A session starts on Interacted. A
 * node with options waits for Choose, numbered among the options whose conditions hold; a node
 * without options advances on Interact or Choose(0). Only players already in a dialogue when the
 * tick began are advanced, so the Interact that opened a dialogue does not also skip its first
 * line.
 */
public class DialogueSystem implements SimSystem {
  private final Content content;
  private final EffectApplier effectApplier;

  public DialogueSystem(Content content, EffectApplier effectApplier) {
    this.content = content;
    this.effectApplier = effectApplier;
  }

  @Override
  public StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar) {
    WorldState current = state;
    List<Event> events = new ArrayList<>();
    for (Event event : eventsSoFar) {
      if (event instanceof Event.Interacted interacted) {
        StepResult started = start(current, interacted);
        current = started.state();
        events.addAll(started.events());
      }
    }
    Set<String> playerIdsInDialogue = state.dialogueByPlayerId().keySet();
    for (Command command : commands) {
      if (playerIdsInDialogue.contains(command.playerId())) {
        StepResult progressed = progress(current, command);
        current = progressed.state();
        events.addAll(progressed.events());
      }
    }
    return new StepResult(current, events);
  }

  private StepResult start(WorldState state, Event.Interacted interacted) {
    Actor player = state.actorById().get(interacted.playerId());
    Actor npc = state.actorById().get(interacted.actorId());
    if (player == null
        || player.kind() != ActorKind.PLAYER
        || state.dialogueByPlayerId().containsKey(player.id())
        || npc == null
        || npc.dialogueId() == null) {
      return unchanged(state);
    }
    DialogueDefinition definition = content.dialogueById().get(npc.dialogueId());
    if (definition == null || !definition.nodeById().containsKey(definition.start())) {
      return unchanged(state);
    }
    return enter(state, player.id(), npc.id(), definition, definition.start());
  }

  private StepResult progress(WorldState state, Command command) {
    DialogueSession session = state.dialogueByPlayerId().get(command.playerId());
    if (session == null) {
      return unchanged(state);
    }
    DialogueDefinition definition = content.dialogueById().get(session.dialogueId());
    DialogueDefinition.Node node =
        definition == null ? null : definition.nodeById().get(session.nodeId());
    if (node == null) {
      return end(state, command.playerId(), session);
    }
    List<DialogueDefinition.Option> options = visibleOptions(state, node);
    if (options.isEmpty()) {
      boolean advances =
          command instanceof Command.Interact
              || (command instanceof Command.Choose choose && choose.optionIndex() == 0);
      return advances
          ? goTo(state, command.playerId(), session, definition, node.next())
          : unchanged(state);
    }
    if (command instanceof Command.Choose choose
        && choose.optionIndex() >= 0
        && choose.optionIndex() < options.size()) {
      DialogueDefinition.Option option = options.get(choose.optionIndex());
      StepResult applied = effectApplier.apply(state, option.effects());
      StepResult next =
          goTo(applied.state(), command.playerId(), session, definition, option.next());
      List<Event> events = new ArrayList<>(applied.events());
      events.addAll(next.events());
      return new StepResult(next.state(), events);
    }
    return unchanged(state);
  }

  private StepResult goTo(
      WorldState state,
      String playerId,
      DialogueSession session,
      DialogueDefinition definition,
      String nodeId) {
    if (nodeId == null || !definition.nodeById().containsKey(nodeId)) {
      return end(state, playerId, session);
    }
    return enter(state, playerId, session.actorId(), definition, nodeId);
  }

  private StepResult enter(
      WorldState state,
      String playerId,
      String actorId,
      DialogueDefinition definition,
      String nodeId) {
    DialogueDefinition.Node node = definition.nodeById().get(nodeId);
    WorldState entered =
        state.withDialogue(playerId, new DialogueSession(definition.id(), nodeId, actorId));
    StepResult effects = effectApplier.apply(entered, node.effects());
    List<Event> events = new ArrayList<>(effects.events());
    events.add(
        new Event.Said(
            playerId,
            node.speakerId() == null ? actorId : node.speakerId(),
            node.text(),
            visibleOptions(effects.state(), node).stream()
                .map(DialogueDefinition.Option::text)
                .toList()));
    return new StepResult(effects.state(), events);
  }

  private StepResult end(WorldState state, String playerId, DialogueSession session) {
    return new StepResult(
        state.withoutDialogue(playerId),
        List.of(new Event.DialogueEnded(playerId, session.dialogueId())));
  }

  // ponytail: visibility is read when a choice is made, not frozen when the line is shown; a flag
  // another player changes in between can shift the numbering. Freeze it in the session if needed.
  private List<DialogueDefinition.Option> visibleOptions(
      WorldState state, DialogueDefinition.Node node) {
    return node.options().stream()
        .filter(option -> option.conditions().stream().allMatch(c -> c.holds(state)))
        .toList();
  }

  private StepResult unchanged(WorldState state) {
    return new StepResult(state, List.of());
  }
}
