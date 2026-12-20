package vendredi.soir.nofy.sim.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.content.Condition;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.DialogueDefinition;
import vendredi.soir.nofy.sim.content.DialogueDefinition.Node;
import vendredi.soir.nofy.sim.content.DialogueDefinition.Option;
import vendredi.soir.nofy.sim.content.Effect;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.DialogueSession;
import vendredi.soir.nofy.sim.model.WorldState;

class DialogueSystemTest {
  private static final Condition HAS_KEY = new Condition("key", Condition.Comparison.EQ, 1);

  private final DialogueDefinition definition =
      new DialogueDefinition(
          "d",
          "hello",
          Map.of(
              "hello",
              new Node(
                  "eric",
                  "Hi",
                  List.of(
                      new Option(
                          "Wave",
                          List.of(),
                          List.of(
                              new Effect.SetFlag("eric_friend", 1),
                              new Effect.Raise("eric_befriended")),
                          "thanks"),
                      new Option("Secret", List.of(HAS_KEY), List.of(), "secret"),
                      new Option("Ignore", List.of(), List.of(), null)),
                  null,
                  List.of()),
              "thanks",
              new Node(null, "Yay", List.of(), "bye", List.of(new Effect.AddFlag("talked", 1))),
              "bye",
              new Node("eric", "Bye", List.of(), null, List.of()),
              "secret",
              new Node("eric", "Psst", List.of(), null, List.of())));

  private final DialogueSystem system =
      new DialogueSystem(
          new Content(Map.of("d", definition), Map.of(), List.of()), new EffectApplier());

  private final WorldState world =
      Worlds.with(
          Worlds.player("p", 0, 0), Worlds.player("q", 1, 0), Worlds.npc("eric", 5, 0, "d"));

  private StepResult step(WorldState state, List<Command> commands, List<Event> events) {
    return system.step(state, commands, events);
  }

  private WorldState at(WorldState state, String playerId, String nodeId) {
    return state.withDialogue(playerId, new DialogueSession("d", nodeId, "eric"));
  }

  private DialogueSession session(StepResult result, String playerId) {
    return result.state().dialogueByPlayerId().get(playerId);
  }

  @Test
  void startsOnInteracted_showingOnlyTheVisibleOptions() {
    StepResult result = step(world, List.of(), List.of(new Event.Interacted("p", "eric")));

    assertEquals("hello", session(result, "p").nodeId());
    assertEquals(
        List.of(new Event.Said("p", "eric", "Hi", List.of("Wave", "Ignore"))), result.events());
  }

  @Test
  void theInteractThatOpenedTheDialogueDoesNotAlsoAdvanceIt() {
    StepResult result =
        step(world, List.of(new Command.Interact("p")), List.of(new Event.Interacted("p", "eric")));

    assertEquals("hello", session(result, "p").nodeId());
    assertEquals(1, result.events().size());
  }

  @Test
  void aChoiceAppliesItsEffects_thenEntersTheNextNodeWithItsOwnEffects() {
    StepResult result =
        step(at(world, "p", "hello"), List.of(new Command.Choose("p", 0)), List.of());

    assertEquals(
        List.of(
            new Event.FlagChanged("eric_friend", 1),
            new Event.Raised("eric_befriended"),
            new Event.FlagChanged("talked", 1),
            new Event.Said("p", "eric", "Yay", List.of())),
        result.events());
    assertEquals("thanks", session(result, "p").nodeId());
    assertEquals(1, result.state().flag("eric_friend"));
  }

  @Test
  void aChoiceIsNumberedAmongTheVisibleOptions() {
    WorldState withKey = at(world, "p", "hello").withFlag("key", 1);

    assertEquals(
        "secret",
        session(step(withKey, List.of(new Command.Choose("p", 1)), List.of()), "p").nodeId());
    StepResult ignored =
        step(at(world, "p", "hello"), List.of(new Command.Choose("p", 1)), List.of());
    assertEquals(List.of(new Event.DialogueEnded("p", "d")), ignored.events());
    assertFalse(ignored.state().dialogueByPlayerId().containsKey("p"));
  }

  @Test
  void anIndexOutOfRangeChangesNothing() {
    WorldState state = at(world, "p", "hello");

    assertEquals(
        state,
        step(state, List.of(new Command.Choose("p", 2), new Command.Choose("p", -1)), List.of())
            .state());
  }

  @Test
  void aNodeWithoutOptionsAdvancesOnInteractOrChooseZero_thenEnds() {
    WorldState thanks = at(world, "p", "thanks");

    assertEquals(
        "bye", session(step(thanks, List.of(new Command.Interact("p")), List.of()), "p").nodeId());
    assertEquals(
        "bye", session(step(thanks, List.of(new Command.Choose("p", 0)), List.of()), "p").nodeId());
    assertEquals(thanks, step(thanks, List.of(new Command.Choose("p", 1)), List.of()).state());
    assertEquals(
        List.of(new Event.DialogueEnded("p", "d")),
        step(at(world, "p", "bye"), List.of(new Command.Interact("p")), List.of()).events());
  }

  @Test
  void interactDoesNotPickAnOption() {
    WorldState state = at(world, "p", "hello");

    assertEquals(state, step(state, List.of(new Command.Interact("p")), List.of()).state());
  }

  @Test
  void eachPlayerHasAnIndependentSession() {
    WorldState state = at(at(world, "p", "hello"), "q", "thanks");

    StepResult result = step(state, List.of(new Command.Choose("p", 1)), List.of());

    assertFalse(result.state().dialogueByPlayerId().containsKey("p"));
    assertEquals("thanks", session(result, "q").nodeId());
  }

  @Test
  void doesNotStartWithoutADialogueOrWhenTheRequesterIsBusy() {
    WorldState mute = Worlds.with(Worlds.player("p", 0, 0), Worlds.npc("eric", 5, 0, null));
    WorldState missing = Worlds.with(Worlds.player("p", 0, 0), Worlds.npc("eric", 5, 0, "nope"));
    WorldState busy = at(world, "p", "thanks");
    List<Event> interacted = List.of(new Event.Interacted("p", "eric"));

    assertTrue(step(mute, List.of(), interacted).state().dialogueByPlayerId().isEmpty());
    assertTrue(step(missing, List.of(), interacted).state().dialogueByPlayerId().isEmpty());
    assertEquals("thanks", session(step(busy, List.of(), interacted), "p").nodeId());
  }

  @Test
  void aSessionWhoseNodeNoLongerExistsEnds() {
    WorldState state = at(world, "p", "gone");

    StepResult result = step(state, List.of(new Command.Choose("p", 0)), List.of());

    assertEquals(List.of(new Event.DialogueEnded("p", "d")), result.events());
  }
}
