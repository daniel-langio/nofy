package vendredi.soir.nofy.sim.command;

/** What a player asks the host to do. Applied at the next tick. */
public sealed interface Command {
  String playerId();

  /** Desired direction, each axis in [-1, 1]; the host clamps it. */
  record Move(String playerId, float dx, float dy) implements Command {}

  record Interact(String playerId) implements Command {}

  record Choose(String playerId, int optionIndex) implements Command {}

  record Jump(String playerId) implements Command {}

  /** Pushes the nearest actor in front of the player. */
  record Push(String playerId) implements Command {}
}
