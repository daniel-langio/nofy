package vendredi.soir.nofy.sim.content;

import java.util.List;
import java.util.Map;

/** The authored game: dialogues, cutscenes and rules. Loaded from assets/data/game. */
public record Content(
    Map<String, DialogueDefinition> dialogueById,
    Map<String, CutsceneDefinition> cutsceneById,
    List<Rule> rules) {
  public Content {
    dialogueById = Map.copyOf(dialogueById);
    cutsceneById = Map.copyOf(cutsceneById);
    rules = List.copyOf(rules);
  }

  public static Content empty() {
    return new Content(Map.of(), Map.of(), List.of());
  }
}
