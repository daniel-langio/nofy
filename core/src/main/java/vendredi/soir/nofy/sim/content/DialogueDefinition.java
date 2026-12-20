package vendredi.soir.nofy.sim.content;

import java.util.List;
import java.util.Map;

/** A tree of nodes. A node with no options ends the dialogue after its line, or goes to next. */
public record DialogueDefinition(String id, String start, Map<String, Node> nodeById) {
  public DialogueDefinition {
    nodeById = Map.copyOf(nodeById);
  }

  public record Node(
      String speakerId, String text, List<Option> options, String next, List<Effect> effects) {
    public Node {
      options = List.copyOf(options == null ? List.of() : options);
      effects = List.copyOf(effects == null ? List.of() : effects);
    }
  }

  /**
   * An option is offered when every condition holds; choosing it applies effects, then goes to
   * next.
   */
  public record Option(String text, List<Condition> conditions, List<Effect> effects, String next) {
    public Option {
      conditions = List.copyOf(conditions == null ? List.of() : conditions);
      effects = List.copyOf(effects == null ? List.of() : effects);
    }
  }
}
