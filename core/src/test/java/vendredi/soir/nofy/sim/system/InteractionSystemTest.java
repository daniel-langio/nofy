package vendredi.soir.nofy.sim.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.DialogueSession;
import vendredi.soir.nofy.sim.model.WorldState;

class InteractionSystemTest {
  private final InteractionSystem system = new InteractionSystem();

  private List<Event> interact(WorldState state, String... playerIds) {
    return system
        .step(
            state,
            Arrays.stream(playerIds).map(id -> (Command) new Command.Interact(id)).toList(),
            List.of())
        .events();
  }

  @Test
  void interactsWithTheNearestNpcThatHasADialogue() {
    WorldState state =
        Worlds.with(
            Worlds.player("p", 0, 0),
            Worlds.npc("far", 15, 0, "d"),
            Worlds.npc("near", 5, 0, "d"),
            Worlds.npc("mute", 1, 0, null));

    assertEquals(List.of(new Event.Interacted("p", "near")), interact(state, "p"));
  }

  @Test
  void breaksATieByActorId() {
    WorldState state =
        Worlds.with(
            Worlds.player("p", 0, 0), Worlds.npc("b", 5, 0, "d"), Worlds.npc("a", -5, 0, "d"));

    assertEquals(List.of(new Event.Interacted("p", "a")), interact(state, "p"));
  }

  @Test
  void reachIsTwentyUnits() {
    WorldState inReach = Worlds.with(Worlds.player("p", 0, 0), Worlds.npc("n", 20, 0, "d"));
    WorldState tooFar = Worlds.with(Worlds.player("p", 0, 0), Worlds.npc("n", 20.5f, 0, "d"));

    assertEquals(1, interact(inReach, "p").size());
    assertEquals(List.of(), interact(tooFar, "p"));
  }

  @Test
  void ignoresPlayersInADialogueAndEveryoneDuringACutscene() {
    WorldState talking =
        Worlds.with(Worlds.player("p", 0, 0), Worlds.npc("n", 1, 0, "d"))
            .withDialogue("p", new DialogueSession("d", "start", "n"));
    WorldState cutscene =
        Worlds.with(Worlds.player("p", 0, 0), Worlds.npc("n", 1, 0, "d"))
            .withCutscene(new CutsceneRun("c", 0, 0));

    assertEquals(List.of(), interact(talking, "p"));
    assertEquals(List.of(), interact(cutscene, "p"));
  }

  @Test
  void eachPlayerInteractsOncePerTick_andUnknownPlayersAreIgnored() {
    WorldState state =
        Worlds.with(Worlds.player("p", 0, 0), Worlds.player("q", 2, 0), Worlds.npc("n", 1, 0, "d"));

    assertEquals(
        List.of(new Event.Interacted("p", "n"), new Event.Interacted("q", "n")),
        interact(state, "p", "p", "q", "ghost"));
  }
}
