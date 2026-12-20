package vendredi.soir.nofy.sim.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.files.FileHandle;
import java.io.File;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.load.DialogueLoader;
import vendredi.soir.nofy.sim.content.load.RuleLoader;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

/** A player talks to Eric, waves back, and the rule starts the celebration cutscene. */
class SimulationFlowTest {
  // Gradle runs core tests with the module as working directory.
  private static final File GAME = new File("../assets/data/game");

  private final Content content =
      new Content(
          new DialogueLoader().loadAll(new FileHandle(new File(GAME, "dialogues"))),
          Map.of(),
          new RuleLoader().load(new FileHandle(new File(GAME, "rules.json"))));
  private final EffectApplier effects = new EffectApplier();
  private final Simulation simulation =
      new Simulation(
          List.of(
              new MovementSystem(new float[] {0, 0, 200, 200}),
              new InteractionSystem(),
              new DialogueSystem(content, effects),
              new RuleSystem(content, effects)));

  @Test
  void interactChooseAndTheRuleStartsTheCutscene() {
    WorldState world =
        Worlds.with(Worlds.player("p", 50, 50), Worlds.npc("eric", 60, 50, "eric-greeting"));

    StepResult greeting = simulation.step(world, List.of(new Command.Interact("p")));

    assertEquals(
        List.of(
            new Event.Interacted("p", "eric"),
            new Event.Said(
                "p", "eric", "Hi! Do you want to see me jump?", List.of("Wave back", "Ignore"))),
        greeting.events());
    assertEquals(1, greeting.state().tick());

    StepResult waved = simulation.step(greeting.state(), List.of(new Command.Choose("p", 0)));

    assertEquals(
        List.of(
            new Event.FlagChanged("eric_friend", 1),
            new Event.Raised("eric_befriended"),
            new Event.Said("p", "eric", "Yay! Watch this!", List.of()),
            new Event.CutsceneStarted("eric-celebrates")),
        waved.events());
    assertEquals("eric-celebrates", waved.state().activeCutscene().orElseThrow().cutsceneId());
    assertEquals(1, waved.state().flag("rule:eric-celebrates"));

    StepResult moving =
        simulation.step(
            waved.state(), List.of(new Command.Move("p", 1, 0), new Command.Interact("p")));

    assertEquals(new Vec2(50, 50), moving.state().actorById().get("p").position());
    assertEquals(List.of(new Event.DialogueEnded("p", "eric-greeting")), moving.events());
    assertTrue(moving.state().dialogueByPlayerId().isEmpty());
  }

  @Test
  void ignoringEndsTheDialogueWithoutTheCutscene() {
    WorldState world =
        Worlds.with(Worlds.player("p", 50, 50), Worlds.npc("eric", 60, 50, "eric-greeting"));
    WorldState greeted = simulation.step(world, List.of(new Command.Interact("p"))).state();

    StepResult ignored = simulation.step(greeted, List.of(new Command.Choose("p", 1)));

    assertEquals(List.of(new Event.DialogueEnded("p", "eric-greeting")), ignored.events());
    assertTrue(ignored.state().activeCutscene().isEmpty());
  }
}
