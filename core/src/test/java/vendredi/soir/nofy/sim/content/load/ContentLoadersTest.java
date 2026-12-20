package vendredi.soir.nofy.sim.content.load;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.badlogic.gdx.files.FileHandle;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vendredi.soir.nofy.sim.content.Condition;
import vendredi.soir.nofy.sim.content.DialogueDefinition;
import vendredi.soir.nofy.sim.content.Effect;
import vendredi.soir.nofy.sim.content.Rule;

class ContentLoadersTest {
  // Gradle runs core tests with the module as working directory.
  private static final File GAME = new File("../assets/data/game");

  @TempDir Path temp;

  @Test
  void loadsTheSampleDialogue() {
    DialogueDefinition definition =
        new DialogueLoader().load(new FileHandle(new File(GAME, "dialogues/eric-greeting.json")));

    assertEquals("eric-greeting", definition.id());
    assertEquals("hello", definition.start());
    DialogueDefinition.Node hello = definition.nodeById().get("hello");
    assertEquals("eric", hello.speakerId());
    assertEquals(
        List.of("Wave back", "Ignore"), hello.options().stream().map(o -> o.text()).toList());
    assertEquals(
        List.of(new Effect.SetFlag("eric_friend", 1), new Effect.Raise("eric_befriended")),
        hello.options().get(0).effects());
    assertEquals("thanks", hello.options().get(0).next());
    assertNull(hello.options().get(1).next());
    assertEquals(List.of(), definition.nodeById().get("thanks").options());
  }

  @Test
  void loadsEveryDialogueOfADirectoryById() {
    assertEquals(
        Set.of("eric-greeting"),
        new DialogueLoader().loadAll(new FileHandle(new File(GAME, "dialogues"))).keySet());
  }

  @Test
  void loadsTheSampleRules() {
    List<Rule> rules = new RuleLoader().load(new FileHandle(new File(GAME, "rules.json")));

    assertEquals(
        List.of(
            new Rule(
                "eric-celebrates",
                "eric_befriended",
                List.of(),
                List.of(new Effect.StartCutscene("eric-celebrates")),
                true)),
        rules);
  }

  @Test
  void readsEveryEffectAndComparison() throws IOException {
    Path file =
        Files.writeString(
            temp.resolve("rules.json"),
            """
            { "rules": [ { "id": "r", "on": "flag:a",
              "conditions": [
                {"flag":"a","op":"eq","value":1}, {"flag":"a","op":"ne","value":1},
                {"flag":"a","op":"gt","value":1}, {"flag":"a","op":"ge","value":1},
                {"flag":"a","op":"lt","value":1}, {"flag":"a","op":"le","value":1}],
              "effects": [
                {"type":"setFlag","name":"a","value":2}, {"type":"addFlag","name":"a","amount":3},
                {"type":"raise","name":"x"}, {"type":"startCutscene","cutsceneId":"c"}] } ] }
            """);

    Rule rule = new RuleLoader().load(new FileHandle(file.toFile())).get(0);

    assertEquals(
        List.of(
            Condition.Comparison.EQ,
            Condition.Comparison.NE,
            Condition.Comparison.GT,
            Condition.Comparison.GE,
            Condition.Comparison.LT,
            Condition.Comparison.LE),
        rule.conditions().stream().map(Condition::comparison).toList());
    assertEquals(
        List.of(
            new Effect.SetFlag("a", 2),
            new Effect.AddFlag("a", 3),
            new Effect.Raise("x"),
            new Effect.StartCutscene("c")),
        rule.effects());
  }

  @Test
  void anUnknownEffectTypeIsRejectedByName() throws IOException {
    Path file =
        Files.writeString(
            temp.resolve("rules.json"),
            "{ \"rules\": [ { \"id\": \"r\", \"on\": \"x\", \"effects\": [ {\"type\":\"explode\"} ]"
                + " } ] }");

    IllegalArgumentException error =
        assertThrows(
            IllegalArgumentException.class,
            () -> new RuleLoader().load(new FileHandle(file.toFile())));

    assertEquals("Unknown effect type: explode", error.getMessage());
  }
}
