package vendredi.soir.nofy.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.badlogic.gdx.files.FileHandle;
import java.io.File;
import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.content.CutsceneDefinition;
import vendredi.soir.nofy.sim.content.CutsceneDefinition.Step;
import vendredi.soir.nofy.sim.content.Effect;
import vendredi.soir.nofy.sim.content.load.CutsceneLoader;
import vendredi.soir.nofy.sim.model.Facing;

class CutsceneLoaderTest {
  @Test
  void loadsTheSampleCutscene() {
    // Gradle runs core tests with the module as working directory.
    CutsceneDefinition definition =
        CutsceneLoader.load(
            new FileHandle(new File("../assets/data/game/cutscenes/eric-celebrates.json")));

    assertEquals("eric-celebrates", definition.id());
    assertEquals(
        List.of(
            new Step.MoveTo("eric", 100, 40, 40),
            new Step.Say("eric", "You waved! Come play!", 90),
            new Step.Play("eric", "hop-and-wave", 130),
            new Step.Do(new Effect.SetFlag("eric_celebrated", 1))),
        definition.steps());
  }

  @Test
  void parsesEveryStepAndEffectType() {
    CutsceneDefinition definition =
        CutsceneLoader.parse(
            """
            { "id": "all", "steps": [
              { "type": "wait", "ticks": 4 },
              { "type": "face", "actor": "a", "facing": "right" },
              { "type": "do", "effect": { "type": "addFlag", "name": "n", "amount": 2 } },
              { "type": "do", "effect": { "type": "raise", "name": "bell" } },
              { "type": "do", "effect": { "type": "startCutscene", "cutsceneId": "next" } }
            ] }
            """);

    assertEquals(
        List.of(
            new Step.Wait(4),
            new Step.Face("a", Facing.RIGHT),
            new Step.Do(new Effect.AddFlag("n", 2)),
            new Step.Do(new Effect.Raise("bell")),
            new Step.Do(new Effect.StartCutscene("next"))),
        definition.steps());
  }

  @Test
  void rejectsAnUnknownStepType() {
    assertThrows(
        IllegalArgumentException.class,
        () -> CutsceneLoader.parse("{ \"id\": \"x\", \"steps\": [ { \"type\": \"dance\" } ] }"));
  }
}
