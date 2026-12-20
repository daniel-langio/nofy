package vendredi.soir.nofy.sim.content.load;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.List;
import vendredi.soir.nofy.sim.content.CutsceneDefinition;
import vendredi.soir.nofy.sim.content.CutsceneDefinition.Step;
import vendredi.soir.nofy.sim.content.Effect;
import vendredi.soir.nofy.sim.model.Facing;

/** Reads assets/data/game/cutscenes/&lt;id&gt;.json; needs no Gdx initialisation. */
public final class CutsceneLoader {
  private CutsceneLoader() {}

  public static CutsceneDefinition load(FileHandle file) {
    return parse(file.readString("UTF-8"));
  }

  public static CutsceneDefinition parse(String json) {
    JsonValue root = new JsonReader().parse(json);
    List<Step> steps = new ArrayList<>();
    for (JsonValue step = root.require("steps").child; step != null; step = step.next) {
      steps.add(step(step));
    }
    return new CutsceneDefinition(root.getString("id"), steps);
  }

  private static Step step(JsonValue json) {
    String type = json.getString("type");
    return switch (type) {
      case "moveTo" ->
          new Step.MoveTo(
              json.getString("actor"),
              json.getFloat("x"),
              json.getFloat("y"),
              json.getFloat("speed"));
      case "say" ->
          new Step.Say(json.getString("actor"), json.getString("text"), json.getInt("ticks"));
      case "wait" -> new Step.Wait(json.getInt("ticks"));
      case "face" ->
          new Step.Face(
              json.getString("actor"), Facing.valueOf(json.getString("facing").toUpperCase()));
      case "play" ->
          new Step.Play(json.getString("actor"), json.getString("action"), json.getInt("ticks"));
      case "do" -> new Step.Do(effect(json.require("effect")));
      default -> throw new IllegalArgumentException("Unknown cutscene step type: " + type);
    };
  }

  private static Effect effect(JsonValue json) {
    String type = json.getString("type");
    return switch (type) {
      case "setFlag" -> new Effect.SetFlag(json.getString("name"), json.getInt("value"));
      case "addFlag" -> new Effect.AddFlag(json.getString("name"), json.getInt("amount"));
      case "raise" -> new Effect.Raise(json.getString("name"));
      case "startCutscene" -> new Effect.StartCutscene(json.getString("cutsceneId"));
      default -> throw new IllegalArgumentException("Unknown effect type: " + type);
    };
  }
}
