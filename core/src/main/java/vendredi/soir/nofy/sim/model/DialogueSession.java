package vendredi.soir.nofy.sim.model;

/** One player's position in a dialogue: the definition and the node being shown. */
public record DialogueSession(String dialogueId, String nodeId, String actorId) {}
