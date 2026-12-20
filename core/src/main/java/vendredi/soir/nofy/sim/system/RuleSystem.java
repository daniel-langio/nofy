package vendredi.soir.nofy.sim.system;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.Rule;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Fires the rules whose trigger is among the events earlier systems emitted this tick: Raised with
 * the rule's name, or FlagChanged for "flag:NAME". The events a rule causes can fire further rules
 * in the same tick. A rule fires at most once per tick; a rule with {@code once} is recorded in the
 * flag "rule:ID" and never fires again.
 */
public class RuleSystem implements SimSystem {
  private static final String FLAG_TRIGGER_PREFIX = "flag:";
  private static final String FIRED_FLAG_PREFIX = "rule:";

  private final Content content;
  private final EffectApplier effectApplier;

  public RuleSystem(Content content, EffectApplier effectApplier) {
    this.content = content;
    this.effectApplier = effectApplier;
  }

  @Override
  public StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar) {
    WorldState current = state;
    List<Event> produced = new ArrayList<>();
    Set<String> firedThisTick = new HashSet<>();
    List<Event> pending = eventsSoFar;
    while (!pending.isEmpty()) {
      List<Event> next = new ArrayList<>();
      for (Rule rule : content.rules()) {
        if (!firedThisTick.contains(rule.id()) && fires(rule, current, pending)) {
          firedThisTick.add(rule.id());
          WorldState marked =
              rule.once() ? current.withFlag(FIRED_FLAG_PREFIX + rule.id(), 1) : current;
          StepResult applied = effectApplier.apply(marked, rule.effects());
          current = applied.state();
          next.addAll(applied.events());
        }
      }
      produced.addAll(next);
      pending = next;
    }
    return new StepResult(current, produced);
  }

  private boolean fires(Rule rule, WorldState state, List<Event> eventsSoFar) {
    return !(rule.once() && state.flag(FIRED_FLAG_PREFIX + rule.id()) != 0)
        && eventsSoFar.stream().anyMatch(event -> triggers(rule, event))
        && rule.conditions().stream().allMatch(condition -> condition.holds(state));
  }

  private boolean triggers(Rule rule, Event event) {
    if (event instanceof Event.Raised raised) {
      return raised.name().equals(rule.on());
    }
    return event instanceof Event.FlagChanged changed
        && (FLAG_TRIGGER_PREFIX + changed.name()).equals(rule.on());
  }
}
