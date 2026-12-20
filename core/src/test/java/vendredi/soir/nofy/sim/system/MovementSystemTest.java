package vendredi.soir.nofy.sim.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.DialogueSession;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

class MovementSystemTest {
  private final MovementSystem system = new MovementSystem(new float[] {0, 0, 100, 100});
  private final String playerId = UUID.randomUUID().toString();

  private Actor stepped(WorldState state, Command... commands) {
    return system.step(state, List.of(commands), List.of()).state().actorById().get(playerId);
  }

  @Test
  void movesOneTickAtThirtyUnitsPerSecond_facingAndWalking() {
    WorldState state = Worlds.with(Worlds.player(playerId, 50, 50));

    Actor actor = stepped(state, new Command.Move(playerId, -1, 0));

    assertEquals(new Vec2(49, 50), actor.position());
    assertEquals(Facing.LEFT, actor.facing());
    assertEquals("walk", actor.action());
  }

  @Test
  void clampsEachAxis_andKeepsDiagonalSpeedAtMostOne() {
    WorldState state = Worlds.with(Worlds.player(playerId, 50, 50));

    Vec2 straight = stepped(state, new Command.Move(playerId, 9, 0)).position();
    Vec2 diagonal = stepped(state, new Command.Move(playerId, 1, 1)).position();

    assertEquals(new Vec2(51, 50), straight);
    assertEquals(1f, diagonal.distanceTo(new Vec2(50, 50)), 1e-5f);
  }

  @Test
  void staysInsideBounds() {
    WorldState state = Worlds.with(Worlds.player(playerId, 100, 0));

    assertEquals(new Vec2(100, 0), stepped(state, new Command.Move(playerId, 1, -1)).position());
  }

  @Test
  void aNonNumberStandsForNoInput() {
    WorldState state = Worlds.with(Worlds.player(playerId, 50, 50));

    Actor actor = stepped(state, new Command.Move(playerId, Float.NaN, Float.POSITIVE_INFINITY));

    assertEquals(new Vec2(50, 50), actor.position());
    assertEquals("idle", actor.action());
  }

  @Test
  void aPlayerWithoutMoveStandsIdle() {
    WorldState state =
        Worlds.with(Worlds.player(playerId, 50, 50).toBuilder().action("walk").build());

    assertEquals("idle", stepped(state).action());
  }

  @Test
  void theLastMoveOfATickWins() {
    WorldState state = Worlds.with(Worlds.player(playerId, 50, 50));

    Actor actor =
        stepped(state, new Command.Move(playerId, 1, 0), new Command.Move(playerId, 0, 1));

    assertEquals(new Vec2(50, 51), actor.position());
  }

  @Test
  void ignoresMoveInADialogue() {
    WorldState state =
        Worlds.with(Worlds.player(playerId, 50, 50).toBuilder().action("walk").build())
            .withDialogue(playerId, new DialogueSession("d", "n", "npc"));

    Actor actor = stepped(state, new Command.Move(playerId, 1, 0));

    assertEquals(new Vec2(50, 50), actor.position());
    assertEquals("idle", actor.action());
  }

  @Test
  void ignoresMoveDuringACutscene() {
    WorldState state =
        Worlds.with(Worlds.player(playerId, 50, 50)).withCutscene(new CutsceneRun("c", 0, 0));

    assertEquals(new Vec2(50, 50), stepped(state, new Command.Move(playerId, 1, 0)).position());
  }

  @Test
  void neverMovesAnNpc() {
    String npcId = UUID.randomUUID().toString();
    WorldState state = Worlds.with(Worlds.npc(npcId, 50, 50, null));

    WorldState next = system.step(state, List.of(new Command.Move(npcId, 1, 0)), List.of()).state();

    assertEquals(new Vec2(50, 50), next.actorById().get(npcId).position());
  }
}
