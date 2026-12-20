package vendredi.soir.nofy.sim.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.content.Condition;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.Effect;
import vendredi.soir.nofy.sim.content.Rule;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.WorldState;

class RuleSystemTest {
  private final RuleSystem system =
      new RuleSystem(
          new Content(
              Map.of(),
              Map.of(),
              List.of(
                  new Rule("r1", "go", List.of(), List.of(new Effect.SetFlag("a", 1)), true),
                  new Rule(
                      "r2",
                      "flag:a",
                      List.of(new Condition("b", Condition.Comparison.GE, 2)),
                      List.of(new Effect.Raise("x")),
                      false),
                  new Rule("r3", "go", List.of(), List.of(new Effect.AddFlag("n", 1)), false))),
          new EffectApplier());

  private StepResult step(WorldState state, Event... events) {
    return system.step(state, List.of(), List.of(events));
  }

  @Test
  void aRaisedEventFiresTheRulesOfThatName() {
    StepResult result = step(WorldState.empty(), new Event.Raised("go"));

    assertEquals(1, result.state().flag("a"));
    assertEquals(
        List.of(new Event.FlagChanged("a", 1), new Event.FlagChanged("n", 1)), result.events());
  }

  @Test
  void anotherNameFiresNothing() {
    StepResult result = step(WorldState.empty(), new Event.Raised("stop"));

    assertEquals(WorldState.empty(), result.state());
    assertEquals(List.of(), result.events());
  }

  @Test
  void aOnceRuleIsRecordedAndNeverFiresAgain() {
    WorldState first = step(WorldState.empty(), new Event.Raised("go")).state();

    assertEquals(1, first.flag("rule:r1"));
    WorldState second = step(first.withFlag("a", 0), new Event.Raised("go")).state();
    assertEquals(0, second.flag("a"));
    assertEquals(2, second.flag("n"));
  }

  @Test
  void aRuleFiresAtMostOncePerTick() {
    StepResult result = step(WorldState.empty(), new Event.Raised("go"), new Event.Raised("go"));

    assertEquals(1, result.state().flag("n"));
  }

  @Test
  void aFlagChangeTriggersWhenItsConditionsHold() {
    Event changed = new Event.FlagChanged("a", 1);

    assertEquals(List.of(), step(WorldState.empty().withFlag("b", 1), changed).events());
    assertEquals(
        List.of(new Event.Raised("x")),
        step(WorldState.empty().withFlag("b", 2), changed).events());
  }

  @Test
  void aRuleFiresOnTheEventsAnotherRuleCaused() {
    StepResult result = step(WorldState.empty().withFlag("b", 2), new Event.Raised("go"));

    assertEquals(
        List.of(
            new Event.FlagChanged("a", 1), new Event.FlagChanged("n", 1), new Event.Raised("x")),
        result.events());
  }
}
