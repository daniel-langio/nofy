package vendredi.soir.nofy.sim.content;

/** A change a dialogue, rule or cutscene makes to the world. */
public sealed interface Effect {
  record SetFlag(String name, int value) implements Effect {}

  record AddFlag(String name, int amount) implements Effect {}

  record Raise(String name) implements Effect {}

  record StartCutscene(String cutsceneId) implements Effect {}
}
