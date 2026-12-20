package vendredi.soir.nofy.sim.content;

import java.util.List;

/**
 * Applies its effects when the named event is raised ({@code Raised} name, or a flag changed to a
 * value, written "flag:NAME") and every condition holds. A rule with {@code once} set fires a
 * single time per world, recorded in the flag "rule:ID".
 */
public record Rule(
    String id, String on, List<Condition> conditions, List<Effect> effects, boolean once) {
  public Rule {
    conditions = List.copyOf(conditions == null ? List.of() : conditions);
    effects = List.copyOf(effects == null ? List.of() : effects);
  }
}
