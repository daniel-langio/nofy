package vendredi.soir.nofy.sim.model;

import java.util.Map;
import java.util.Optional;
import lombok.Builder;

/** Everything the host owns. A tick produces a new value; nothing is mutated. */
@Builder(toBuilder = true)
public record WorldState(
    long tick,
    Map<String, Actor> actorById,
    Map<String, Integer> flagValueByName,
    Map<String, DialogueSession> dialogueByPlayerId,
    CutsceneRun cutscene) {

  public WorldState {
    actorById = Map.copyOf(actorById == null ? Map.of() : actorById);
    flagValueByName = Map.copyOf(flagValueByName == null ? Map.of() : flagValueByName);
    dialogueByPlayerId = Map.copyOf(dialogueByPlayerId == null ? Map.of() : dialogueByPlayerId);
  }

  public static WorldState empty() {
    return WorldState.builder().build();
  }

  public int flag(String name) {
    return flagValueByName.getOrDefault(name, 0);
  }

  public Optional<CutsceneRun> activeCutscene() {
    return Optional.ofNullable(cutscene);
  }

  public WorldState withActor(Actor actor) {
    Map<String, Actor> actors = new java.util.HashMap<>(actorById);
    actors.put(actor.id(), actor);
    return toBuilder().actorById(actors).build();
  }

  public WorldState withFlag(String name, int value) {
    Map<String, Integer> flags = new java.util.HashMap<>(flagValueByName);
    flags.put(name, value);
    return toBuilder().flagValueByName(flags).build();
  }

  public WorldState withDialogue(String playerId, DialogueSession session) {
    Map<String, DialogueSession> sessions = new java.util.HashMap<>(dialogueByPlayerId);
    sessions.put(playerId, session);
    return toBuilder().dialogueByPlayerId(sessions).build();
  }

  public WorldState withoutDialogue(String playerId) {
    Map<String, DialogueSession> sessions = new java.util.HashMap<>(dialogueByPlayerId);
    sessions.remove(playerId);
    return toBuilder().dialogueByPlayerId(sessions).build();
  }

  public WorldState withCutscene(CutsceneRun run) {
    return toBuilder().cutscene(run).build();
  }
}
