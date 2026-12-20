package vendredi.soir.nofy.sim.system;

import java.util.ArrayList;
import java.util.List;
import vendredi.soir.nofy.sim.content.Effect;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.WorldState;

/** Applies effects to the world and reports the events they cause. */
public class EffectApplier {
  public StepResult apply(WorldState state, List<Effect> effects) {
    WorldState current = state;
    List<Event> events = new ArrayList<>();
    for (Effect effect : effects) {
      if (effect instanceof Effect.SetFlag set) {
        current = current.withFlag(set.name(), set.value());
        events.add(new Event.FlagChanged(set.name(), set.value()));
      } else if (effect instanceof Effect.AddFlag add) {
        int value = current.flag(add.name()) + add.amount();
        current = current.withFlag(add.name(), value);
        events.add(new Event.FlagChanged(add.name(), value));
      } else if (effect instanceof Effect.Raise raise) {
        events.add(new Event.Raised(raise.name()));
      } else if (effect instanceof Effect.StartCutscene start
          && current.activeCutscene().isEmpty()) {
        current = current.withCutscene(new CutsceneRun(start.cutsceneId(), 0, 0));
        events.add(new Event.CutsceneStarted(start.cutsceneId()));
      }
    }
    return new StepResult(current, events);
  }
}
