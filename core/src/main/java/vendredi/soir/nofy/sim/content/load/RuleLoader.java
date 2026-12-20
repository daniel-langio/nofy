package vendredi.soir.nofy.sim.content.load;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.List;
import vendredi.soir.nofy.sim.content.Rule;

/** Reads assets/data/game/rules.json. Works without Gdx initialised. */
public class RuleLoader {
  private final EffectReader reader = new EffectReader();

  public List<Rule> load(FileHandle file) {
    List<Rule> rules = new ArrayList<>();
    for (JsonValue json = new JsonReader().parse(file).get("rules").child;
        json != null;
        json = json.next) {
      rules.add(
          new Rule(
              json.getString("id"),
              json.getString("on"),
              reader.conditions(json.get("conditions")),
              reader.effects(json.get("effects")),
              json.getBoolean("once", false)));
    }
    return rules;
  }
}
