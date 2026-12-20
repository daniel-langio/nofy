package vendredi.soir.nofy.sim.content;

import vendredi.soir.nofy.sim.model.WorldState;

/** A flag compared with a value; a missing flag is 0. */
public record Condition(String flag, Comparison comparison, int value) {
  public enum Comparison {
    EQ,
    NE,
    GT,
    GE,
    LT,
    LE
  }

  public boolean holds(WorldState state) {
    int actual = state.flag(flag);
    return switch (comparison) {
      case EQ -> actual == value;
      case NE -> actual != value;
      case GT -> actual > value;
      case GE -> actual >= value;
      case LT -> actual < value;
      case LE -> actual <= value;
    };
  }
}
