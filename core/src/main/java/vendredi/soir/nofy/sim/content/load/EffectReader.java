package vendredi.soir.nofy.sim.content.load;

import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.List;
import vendredi.soir.nofy.sim.content.Condition;
import vendredi.soir.nofy.sim.content.Effect;

/** Reads the effects and conditions shared by dialogues and rules. */
class EffectReader {
  List<Effect> effects(JsonValue array) {
    List<Effect> effects = new ArrayList<>();
    for (JsonValue json = array == null ? null : array.child; json != null; json = json.next) {
      effects.add(effect(json));
    }
    return effects;
  }

  List<Condition> conditions(JsonValue array) {
    List<Condition> conditions = new ArrayList<>();
    for (JsonValue json = array == null ? null : array.child; json != null; json = json.next) {
      conditions.add(
          new Condition(
              json.getString("flag"), comparison(json.getString("op")), json.getInt("value")));
    }
    return conditions;
  }

  private Effect effect(JsonValue json) {
    String type = json.getString("type");
    return switch (type) {
      case "setFlag" -> new Effect.SetFlag(json.getString("name"), json.getInt("value"));
      case "addFlag" -> new Effect.AddFlag(json.getString("name"), json.getInt("amount"));
      case "raise" -> new Effect.Raise(json.getString("name"));
      case "startCutscene" -> new Effect.StartCutscene(json.getString("cutsceneId"));
      default -> throw new IllegalArgumentException("Unknown effect type: " + type);
    };
  }

  private Condition.Comparison comparison(String op) {
    return switch (op) {
      case "eq" -> Condition.Comparison.EQ;
      case "ne" -> Condition.Comparison.NE;
      case "gt" -> Condition.Comparison.GT;
      case "ge" -> Condition.Comparison.GE;
      case "lt" -> Condition.Comparison.LT;
      case "le" -> Condition.Comparison.LE;
      default -> throw new IllegalArgumentException("Unknown comparison: " + op);
    };
  }
}
