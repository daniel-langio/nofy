package vendredi.soir.nofy.sim.event;

import java.util.List;

/** What happened during a tick. Clients present events; only the host decides them. */
public sealed interface Event {
  record Interacted(String playerId, String actorId) implements Event {}

  record Pushed(String pusherId, String targetId) implements Event {}

  record FlagChanged(String name, int value) implements Event {}

  record Raised(String name) implements Event {}

  /** A line spoken by an actor; {@code playerId} is null when everyone sees it (a cutscene). */
  record Said(String playerId, String actorId, String text, List<String> options) implements Event {
    public Said {
      options = List.copyOf(options == null ? List.of() : options);
    }
  }

  record DialogueEnded(String playerId, String dialogueId) implements Event {}

  record CutsceneStarted(String cutsceneId) implements Event {}

  record CutsceneEnded(String cutsceneId) implements Event {}
}
