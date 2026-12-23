package vendredi.soir.nofy.sim.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

class GeyserSystemTest {
  private final GeyserSystem system = new GeyserSystem();

  private static Actor geyser() {
    return Actor.builder()
        .id("g")
        .kind(ActorKind.GEYSER)
        .position(new Vec2(100, 100))
        .facing(Facing.RIGHT)
        .action("idle")
        .radius(20)
        .build();
  }

  private static WorldState world(long tick, Actor... actors) {
    WorldState state = WorldState.empty().toBuilder().tick(tick).build().withActor(geyser());
    for (Actor actor : actors) {
      state = state.withActor(actor);
    }
    return state;
  }

  private StepResult step(WorldState state) {
    return system.step(state, List.of(), List.of());
  }

  private static float shoveDistance(WorldState state, String id) {
    return state.actorById().get(id).drift().length() * ActionSystem.DRIFT_TICKS;
  }

  @Test
  void aGeyserEruptsOnlyDuringItsEruption() {
    assertEquals("erupt", step(world(0)).state().actorById().get("g").action());
    assertEquals(
        "idle", step(world(GeyserSystem.ERUPTION_TICKS)).state().actorById().get("g").action());
    assertEquals(
        "erupt", step(world(GeyserSystem.PERIOD_TICKS)).state().actorById().get("g").action());
  }

  @Test
  void anActorInsideIsThrownTheWholeDistanceAwayFromTheCentre() {
    Actor nori = Worlds.player("a", 100, 108);

    StepResult result = step(world(0, nori));

    Actor pushed = result.state().actorById().get("a");
    assertEquals("pushed", pushed.action());
    assertEquals(GeyserSystem.PUSH_DISTANCE, shoveDistance(result.state(), "a"), 0.01f);
    assertTrue(pushed.drift().y() > 0f);
    assertEquals(List.of(new Event.Pushed("g", "a")), result.events());
  }

  @Test
  void theDeeperTheOverlapTheStrongerThePush() {
    Actor inside = Worlds.player("deep", 100, 110);
    Actor grazing = Worlds.player("edge", 100 + 20 - 1, 100);

    WorldState result = step(world(0, inside, grazing)).state();

    assertTrue(shoveDistance(result, "edge") > 0f);
    assertTrue(shoveDistance(result, "edge") < shoveDistance(result, "deep"));
    assertEquals(6f / 10f * GeyserSystem.PUSH_DISTANCE, shoveDistance(result, "edge"), 0.01f);
  }

  @Test
  void anActorApartFromTheGeyserIsLeftAlone() {
    WorldState result = step(world(0, Worlds.player("a", 100 + 20 + 5 + 1, 100))).state();

    assertEquals("idle", result.actorById().get("a").action());
  }

  @Test
  void anActorWhoseFeetAreOutsideIsLeftAloneEvenIfItsBodyTouchesTheWater() {
    WorldState result = step(world(0, Worlds.player("a", 100 + 20 + 3, 100))).state();

    assertEquals("idle", result.actorById().get("a").action());
  }

  @Test
  void aDormantGeyserPushesNobody() {
    StepResult result = step(world(GeyserSystem.ERUPTION_TICKS, Worlds.player("a", 100, 108)));

    assertEquals("idle", result.state().actorById().get("a").action());
    assertTrue(result.events().isEmpty());
  }

  @Test
  void anActorAlreadyBeingPushedIsNotPushedAgain() {
    Actor flying =
        Worlds.player("a", 100, 108).toBuilder().action("pushed").actionTicks(12).build();

    StepResult result = step(world(0, flying));

    assertEquals(12, result.state().actorById().get("a").actionTicks());
    assertTrue(result.events().isEmpty());
  }
}
