package vendredi.soir.nofy.sim.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;

class PushTest {
  private static Actor at(String id, float x, float y, Facing facing) {
    return Actor.builder()
        .id(id)
        .kind(ActorKind.PLAYER)
        .position(new Vec2(x, y))
        .facing(facing)
        .action("idle")
        .build();
  }

  @Test
  void aFacingPushSendsTheTargetWhereTheInitiatorLooks() {
    Actor pushed =
        new FacingPush(20f).apply(at("a", 0, 0, Facing.LEFT), at("b", -5, 0, Facing.RIGHT), 1f);

    assertEquals("pushed", pushed.action());
    assertEquals(Push.PUSHED_TICKS, pushed.actionTicks());
    assertEquals(new Vec2(-20f / Push.DRIFT_TICKS, 0f), pushed.drift());
  }

  @Test
  void aRadialPushSendsTheTargetAwayFromTheInitiator() {
    Actor pushed =
        new RadialPush(10f).apply(at("g", 0, 0, Facing.RIGHT), at("b", 0, -4, Facing.RIGHT), 1f);

    assertEquals(new Vec2(0f, -10f / Push.DRIFT_TICKS), pushed.drift());
  }

  @Test
  void aTargetOnTheCentreIsSentUp() {
    Actor pushed =
        new RadialPush(10f).apply(at("g", 3, 3, Facing.RIGHT), at("b", 3, 3, Facing.RIGHT), 1f);

    assertEquals(new Vec2(0f, 10f / Push.DRIFT_TICKS), pushed.drift());
  }

  @Test
  void intensityScalesTheDistance() {
    Actor pushed =
        new FacingPush(20f).apply(at("a", 0, 0, Facing.RIGHT), at("b", 5, 0, Facing.RIGHT), 0.25f);

    assertEquals(new Vec2(5f / Push.DRIFT_TICKS, 0f), pushed.drift());
  }
}
