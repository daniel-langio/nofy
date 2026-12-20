package vendredi.soir.nofy.sim.system;

import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.CutsceneDefinition;
import vendredi.soir.nofy.sim.content.CutsceneDefinition.Step;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Runs the active cutscene one step at a time; a step that finishes hands over on the next tick.
 */
public class CutsceneSystem implements SimSystem {
  private static final String IDLE = "idle";
  private static final String WALK = "walk";

  private final Content content;
  private final EffectApplier effectApplier;

  public CutsceneSystem(Content content, EffectApplier effectApplier) {
    this.content = content;
    this.effectApplier = effectApplier;
  }

  @Override
  public StepResult step(WorldState state, List<Command> commands, List<Event> eventsSoFar) {
    CutsceneRun run = state.cutscene();
    if (run == null) {
      return new StepResult(state, List.of());
    }
    CutsceneDefinition definition = content.cutsceneById().get(run.cutsceneId());
    if (definition == null || run.stepIndex() >= definition.steps().size()) {
      return end(state, run);
    }
    Progress progress = play(state, run, definition.steps().get(run.stepIndex()));
    if (!progress.finished()) {
      return new StepResult(progress.state().withCutscene(run.ticked()), progress.events());
    }
    if (run.stepIndex() + 1 < definition.steps().size()) {
      return new StepResult(progress.state().withCutscene(run.next()), progress.events());
    }
    StepResult ended = end(progress.state(), run);
    return new StepResult(
        ended.state(), Stream.concat(progress.events().stream(), ended.events().stream()).toList());
  }

  private StepResult end(WorldState state, CutsceneRun run) {
    return new StepResult(
        state.toBuilder().cutscene(null).build(),
        List.of(new Event.CutsceneEnded(run.cutsceneId())));
  }

  private Progress play(WorldState state, CutsceneRun run, Step step) {
    if (step instanceof Step.MoveTo moveTo) {
      return moveTo(state, moveTo);
    }
    if (step instanceof Step.Say say) {
      return say(state, run, say);
    }
    if (step instanceof Step.Wait wait) {
      return new Progress(state, List.of(), run.stepTick() + 1 >= wait.ticks());
    }
    if (step instanceof Step.Face face) {
      return onActor(state, face.actorId(), a -> a.toBuilder().facing(face.facing()).build(), true);
    }
    if (step instanceof Step.Play play) {
      boolean finished = run.stepTick() + 1 >= play.ticks();
      String action = finished ? IDLE : play.action();
      return onActor(state, play.actorId(), a -> a.toBuilder().action(action).build(), finished);
    }
    StepResult applied = effectApplier.apply(state, List.of(((Step.Do) step).effect()));
    return new Progress(applied.state(), applied.events(), true);
  }

  private Progress moveTo(WorldState state, Step.MoveTo step) {
    Actor actor = state.actorById().get(step.actorId());
    if (actor == null) {
      return new Progress(state, List.of(), true);
    }
    Vec2 position = actor.position();
    Vec2 target = new Vec2(step.x(), step.y());
    float stride = step.speed() / Simulation.TICKS_PER_SECOND;
    float distance = position.distanceTo(target);
    if (distance <= stride) {
      return new Progress(
          state.withActor(actor.toBuilder().position(target).action(IDLE).build()),
          List.of(),
          true);
    }
    float dx = target.x() - position.x();
    Vec2 offset = new Vec2(dx, target.y() - position.y()).scaled(stride / distance);
    Facing facing = dx < 0 ? Facing.LEFT : dx > 0 ? Facing.RIGHT : actor.facing();
    return new Progress(
        state.withActor(
            actor.toBuilder().position(position.plus(offset)).facing(facing).action(WALK).build()),
        List.of(),
        false);
  }

  private Progress say(WorldState state, CutsceneRun run, Step.Say step) {
    if (!state.actorById().containsKey(step.actorId())) {
      return new Progress(state, List.of(), true);
    }
    List<Event> events =
        run.stepTick() == 0
            ? List.of(new Event.Said(null, step.actorId(), step.text(), List.of()))
            : List.of();
    return new Progress(state, events, run.stepTick() + 1 >= step.ticks());
  }

  private Progress onActor(
      WorldState state, String actorId, UnaryOperator<Actor> change, boolean finished) {
    Actor actor = state.actorById().get(actorId);
    if (actor == null) {
      return new Progress(state, List.of(), true);
    }
    return new Progress(state.withActor(change.apply(actor)), List.of(), finished);
  }

  private record Progress(WorldState state, List<Event> events, boolean finished) {}
}
