package vendredi.soir.nofy.sim.content.load;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vendredi.soir.nofy.sim.content.DialogueDefinition;

/** Reads assets/data/game/dialogues/&lt;id&gt;.json. Works without Gdx initialised. */
public class DialogueLoader {
  private final EffectReader reader = new EffectReader();

  public DialogueDefinition load(FileHandle file) {
    JsonValue json = new JsonReader().parse(file);
    Map<String, DialogueDefinition.Node> nodeById = new HashMap<>();
    for (JsonValue node = json.get("nodes").child; node != null; node = node.next) {
      nodeById.put(node.name, node(node));
    }
    return new DialogueDefinition(json.getString("id"), json.getString("start"), nodeById);
  }

  /** Every .json file of the directory, by dialogue id. */
  public Map<String, DialogueDefinition> loadAll(FileHandle dir) {
    Map<String, DialogueDefinition> dialogueById = new HashMap<>();
    for (FileHandle file : dir.list(".json")) {
      DialogueDefinition definition = load(file);
      dialogueById.put(definition.id(), definition);
    }
    return dialogueById;
  }

  private DialogueDefinition.Node node(JsonValue json) {
    List<DialogueDefinition.Option> options = new ArrayList<>();
    JsonValue optionArray = json.get("options");
    for (JsonValue option = optionArray == null ? null : optionArray.child;
        option != null;
        option = option.next) {
      options.add(
          new DialogueDefinition.Option(
              option.getString("text"),
              reader.conditions(option.get("conditions")),
              reader.effects(option.get("effects")),
              option.getString("next", null)));
    }
    return new DialogueDefinition.Node(
        json.getString("speaker", null),
        json.getString("text"),
        options,
        json.getString("next", null),
        reader.effects(json.get("effects")));
  }
}
