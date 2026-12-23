package vendredi.soir.nofy.sim.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.DialogueSession;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.WorldState;

class ActionSystemTest {
  private final ActionSystem system = new ActionSystem(new float[] {0, 0, 200, 200});

  private StepResult step(WorldState state, Command... commands) {
    return system.step(state, List.of(commands), List.of());
  }

  private WorldState run(WorldState state, int ticks) {
    WorldState current = state;
    for (int i = 0; i < ticks; i++) {
      current = step(current).state();
    }
    return current;
  }

  private static Actor actor(WorldState state, String id) {
    return state.actorById().get(id);
  }

  @Test
  void aJumpLocksThePlayerForTheLengthOfTheClip() {
    WorldState jumping =
        step(Worlds.with(Worlds.player("a", 50, 50)), new Command.Jump("a")).state();

    assertEquals("jump", actor(jumping, "a").action());
    assertEquals(ActionSystem.JUMP_TICKS, actor(jumping, "a").actionTicks());
    WorldState landed = run(jumping, ActionSystem.JUMP_TICKS);
    assertEquals("idle", actor(landed, "a").action());
    assertEquals(0, actor(landed, "a").actionTicks());
  }

  @Test
  void aBusyPlayerCannotStartAnotherAction() {
    WorldState jumping =
        step(Worlds.with(Worlds.player("a", 50, 50)), new Command.Jump("a")).state();

    WorldState after = step(jumping, new Command.Push("a")).state();

    assertEquals("jump", actor(after, "a").action());
    assertEquals(ActionSystem.JUMP_TICKS - 1, actor(after, "a").actionTicks());
  }

  @Test
  void aPushShovesTheNearestActorInFrontAndNotOneBehind() {
    WorldState world =
        Worlds.with(
            Worlds.player("a", 50, 50),
            Worlds.player("front-far", 75, 50),
            Worlds.player("front-near", 65, 50),
            Worlds.player("behind", 40, 50));
    WorldState pushing = step(world, new Command.Push("a")).state();

    List<Event> all = new java.util.ArrayList<>();
    WorldState current = pushing;
    for (int i = 0; i < ActionSystem.PUSH_TICKS; i++) {
      StepResult result = step(current);
      current = result.state();
      all.addAll(result.events());
    }

    assertEquals(List.of(new Event.Pushed("a", "front-near")), all);
    assertEquals(
        65 + ActionSystem.PUSH_DISTANCE, actor(current, "front-near").position().x(), 0.01f);
    assertEquals(75, actor(current, "front-far").position().x());
    assertEquals(40, actor(current, "behind").position().x());
  }

  @Test
  void theTargetPlaysPushedThenReturnsToIdle() {
    WorldState world = Worlds.with(Worlds.player("a", 50, 50), Worlds.npc("n", 65, 50, null));
    WorldState current = step(world, new Command.Push("a")).state();
    current = run(current, ActionSystem.PUSH_LANDS_AFTER_TICKS);

    assertEquals("pushed", actor(current, "n").action());
    WorldState recovered = run(current, ActionSystem.PUSHED_TICKS);
    assertEquals("idle", actor(recovered, "n").action());
    assertEquals(0, actor(recovered, "n").drift().x());
  }

  @Test
  void facingLeftPushesLeft() {
    Actor pusher = Worlds.player("a", 100, 50).toBuilder().facing(Facing.LEFT).build();
    WorldState world = Worlds.with(pusher, Worlds.player("b", 85, 50));
    WorldState current = run(step(world, new Command.Push("a")).state(), ActionSystem.PUSH_TICKS);

    assertEquals(85 - ActionSystem.PUSH_DISTANCE, actor(current, "b").position().x(), 0.01f);
  }

  @Test
  void anActorOutOfRangeOrOutsideTheConeIsNotPushed() {
    WorldState world =
        Worlds.with(
            Worlds.player("a", 50, 50),
            Worlds.player("far", 50 + 2 * Actor.DEFAULT_RADIUS + ActionSystem.PUSH_REACH + 1, 50),
            Worlds.player("beside", 55, 90));
    WorldState current = run(step(world, new Command.Push("a")).state(), ActionSystem.PUSH_TICKS);

    assertEquals("idle", actor(current, "far").action());
    assertEquals("idle", actor(current, "beside").action());
  }

  @Test
  void aPushedActorStaysInsideTheBounds() {
    WorldState world = Worlds.with(Worlds.player("a", 180, 50), Worlds.player("b", 195, 50));
    WorldState current =
        run(step(world, new Command.Push("a")).state(), ActionSystem.PUSH_TICKS + 5);

    assertEquals(200, actor(current, "b").position().x());
  }

  @Test
  void nothingStartsInACutsceneOrADialogue() {
    WorldState cutscene =
        Worlds.with(Worlds.player("a", 50, 50)).withCutscene(new CutsceneRun("c", 0, 0));
    WorldState dialogue =
        Worlds.with(Worlds.player("a", 50, 50))
            .withDialogue("a", new DialogueSession("d", "n", "x"));

    assertEquals("idle", actor(step(cutscene, new Command.Jump("a")).state(), "a").action());
    assertEquals("idle", actor(step(dialogue, new Command.Push("a")).state(), "a").action());
  }

  @Test
  void anActorInADialogueCannotBePushed() {
    WorldState world =
        Worlds.with(Worlds.player("a", 50, 50), Worlds.player("b", 65, 50))
            .withDialogue("b", new DialogueSession("d", "n", "x"));
    WorldState current = run(step(world, new Command.Push("a")).state(), ActionSystem.PUSH_TICKS);

    assertTrue(actor(current, "b").position().x() == 65f);
  }

  @Test
  void theSameInputGivesTheSameWorld() {
    WorldState world = Worlds.with(Worlds.player("a", 50, 50), Worlds.player("b", 65, 50));

    assertEquals(
        run(step(world, new Command.Push("a")).state(), 50),
        run(step(world, new Command.Push("a")).state(), 50));
  }
}
