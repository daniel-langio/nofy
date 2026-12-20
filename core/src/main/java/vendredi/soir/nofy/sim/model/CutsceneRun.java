package vendredi.soir.nofy.sim.model;

/** The cutscene being played: the step it is at and the ticks spent in that step. */
public record CutsceneRun(String cutsceneId, int stepIndex, int stepTick) {
  public CutsceneRun next() {
    return new CutsceneRun(cutsceneId, stepIndex + 1, 0);
  }

  public CutsceneRun ticked() {
    return new CutsceneRun(cutsceneId, stepIndex, stepTick + 1);
  }
}
