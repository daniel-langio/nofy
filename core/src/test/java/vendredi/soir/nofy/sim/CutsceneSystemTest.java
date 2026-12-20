package vendredi.soir.nofy.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.CutsceneDefinition;
import vendredi.soir.nofy.sim.content.CutsceneDefinition.Step;
import vendredi.soir.nofy.sim.content.Effect;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;
import vendredi.soir.nofy.sim.system.CutsceneSystem;
import vendredi.soir.nofy.sim.system.EffectApplier;
import vendredi.soir.nofy.sim.system.Simulation;
import vendredi.soir.nofy.sim.system.StepResult;

class CutsceneSystemTest {
  private static final String CUTSCENE_ID = "scene";
  private static final float ONE_UNIT_PER_TICK = Simulation.TICKS_PER_SECOND;

  private static WorldState worldWithEricAt(float x, float y) {
    Actor eric =
        Actor.builder()
            .id("eric")
            .kind(ActorKind.NPC)
            .position(new Vec2(x, y))
            .facing(Facing.LEFT)
            .action("idle")
            .build();
    return WorldState.empty().withActor(eric).withCutscene(new CutsceneRun(CUTSCENE_ID, 0, 0));
  }

  private static CutsceneSystem systemWith(Step... steps) {
    Content content =
        new Content(
            Map.of(),
            Map.of(CUTSCENE_ID, new CutsceneDefinition(CUTSCENE_ID, List.of(steps))),
            List.of());
    return new CutsceneSystem(content, new EffectApplier());
  }

  private static StepResult tick(CutsceneSystem system, WorldState state) {
    return system.step(state, List.of(), List.of());
  }

  private static Actor eric(WorldState state) {
    return state.actorById().get("eric");
  }

  @Test
  void moveTo_walksTowardTargetFacingItThenSnapsAndIdles() {
    CutsceneSystem system = systemWith(new Step.MoveTo("eric", 3, 0, ONE_UNIT_PER_TICK));
    WorldState state = worldWithEricAt(0, 0);

    state = tick(system, state).state();
    assertEquals(1f, eric(state).position().x(), 1e-4f);
    assertEquals("walk", eric(state).action());
    assertEquals(Facing.RIGHT, eric(state).facing());

    state = tick(system, state).state();
    assertEquals(2f, eric(state).position().x(), 1e-4f);
    StepResult last = tick(system, state);

    assertEquals(new Vec2(3, 0), eric(last.state()).position());
    assertEquals("idle", eric(last.state()).action());
    assertNull(last.state().cutscene());
    assertEquals(List.of(new Event.CutsceneEnded(CUTSCENE_ID)), last.events());
  }

  @Test
  void moveTo_leftwardTravelFacesLeft() {
    CutsceneSystem system = systemWith(new Step.MoveTo("eric", 0, 0, ONE_UNIT_PER_TICK));
    WorldState state =
        worldWithEricAt(0, 0)
            .withActor(
                eric(worldWithEricAt(0, 0)).toBuilder()
                    .position(new Vec2(5, 0))
                    .facing(Facing.RIGHT)
                    .build());

    assertEquals(Facing.LEFT, eric(tick(system, state).state()).facing());
  }

  @Test
  void say_emitsOnceOnFirstTickAndHoldsForTicks() {
    CutsceneSystem system = systemWith(new Step.Say("eric", "hi", 2), new Step.Wait(5));
    WorldState state = worldWithEricAt(0, 0);

    StepResult first = tick(system, state);
    StepResult second = tick(system, first.state());
    StepResult third = tick(system, second.state());

    assertEquals(List.of(new Event.Said(null, "eric", "hi", List.of())), first.events());
    assertEquals(List.of(), second.events());
    assertEquals(1, second.state().cutscene().stepIndex());
    assertEquals(List.of(), third.events());
    assertEquals(1, third.state().cutscene().stepIndex());
  }

  @Test
  void wait_holdsForItsTicks() {
    CutsceneSystem system = systemWith(new Step.Wait(3), new Step.Wait(1));
    WorldState state = worldWithEricAt(0, 0);

    state = tick(system, state).state();
    state = tick(system, state).state();
    assertEquals(0, state.cutscene().stepIndex());
    state = tick(system, state).state();
    assertEquals(1, state.cutscene().stepIndex());
  }

  @Test
  void face_setsFacing() {
    CutsceneSystem system = systemWith(new Step.Face("eric", Facing.RIGHT));

    assertEquals(Facing.RIGHT, eric(tick(system, worldWithEricAt(0, 0)).state()).facing());
  }

  @Test
  void play_setsActionThenReturnsToIdle() {
    CutsceneSystem system = systemWith(new Step.Play("eric", "wave", 2), new Step.Wait(9));
    WorldState state = worldWithEricAt(0, 0);

    state = tick(system, state).state();
    assertEquals("wave", eric(state).action());
    state = tick(system, state).state();
    assertEquals("idle", eric(state).action());
  }

  @Test
  void doStep_appliesEffectAndReportsItsEvents_ignoringANestedCutscene() {
    CutsceneSystem system =
        systemWith(
            new Step.Do(new Effect.SetFlag("met", 1)),
            new Step.Do(new Effect.StartCutscene("other")),
            new Step.Wait(9));
    WorldState state = worldWithEricAt(0, 0);

    StepResult first = tick(system, state);
    StepResult second = tick(system, first.state());

    assertEquals(1, first.state().flag("met"));
    assertEquals(List.of(new Event.FlagChanged("met", 1)), first.events());
    assertEquals(List.of(), second.events());
    assertEquals(CUTSCENE_ID, second.state().cutscene().cutsceneId());
  }

  @Test
  void unknownCutsceneEndsImmediately() {
    CutsceneSystem system = new CutsceneSystem(Content.empty(), new EffectApplier());

    StepResult result = tick(system, worldWithEricAt(0, 0));

    assertNull(result.state().cutscene());
    assertEquals(List.of(new Event.CutsceneEnded(CUTSCENE_ID)), result.events());
  }

  @Test
  void stepsOnUnknownActorsAreSkipped() {
    CutsceneSystem system =
        systemWith(
            new Step.MoveTo("ghost", 1, 1, 1),
            new Step.Say("ghost", "boo", 5),
            new Step.Face("ghost", Facing.LEFT),
            new Step.Play("ghost", "wave", 5));
    WorldState state = worldWithEricAt(0, 0);
    List<Event> events = new ArrayList<>();

    for (int i = 0; i < 4; i++) {
      StepResult result = tick(system, state);
      state = result.state();
      events.addAll(result.events());
    }

    assertNull(state.cutscene());
    assertEquals(List.of(new Event.CutsceneEnded(CUTSCENE_ID)), events);
  }

  @Test
  void sameInputGivesSameStates() {
    CutsceneSystem system =
        systemWith(
            new Step.MoveTo("eric", 4, 2, ONE_UNIT_PER_TICK),
            new Step.Say("eric", "hi", 3),
            new Step.Play("eric", "wave", 3),
            new Step.Do(new Effect.AddFlag("n", 2)));

    List<WorldState> first = run(system, 20);
    List<WorldState> second = run(system, 20);

    assertEquals(first, second);
    assertTrue(first.get(first.size() - 1).cutscene() == null);
  }

  private static List<WorldState> run(CutsceneSystem system, int ticks) {
    List<WorldState> states = new ArrayList<>();
    WorldState state = worldWithEricAt(0, 0);
    for (int i = 0; i < ticks; i++) {
      state = tick(system, state).state();
      states.add(state);
    }
    return states;
  }
}
