package vendredi.soir.nofy.sim.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.DialogueSession;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

class WireCodecTest {
  private final WireCodec codec = new WireCodec();

  static WorldState richState() {
    Actor player =
        Actor.builder()
            .id("player-1")
            .kind(ActorKind.PLAYER)
            .position(new Vec2(12.5f, -3.25f))
            .facing(Facing.LEFT)
            .action("pushed")
            .actionTicks(17)
            .drift(new Vec2(1.6f, 0f))
            .build();
    Actor npc =
        Actor.builder()
            .id("eric")
            .kind(ActorKind.NPC)
            .position(new Vec2(40f, 8f))
            .facing(Facing.RIGHT)
            .action("idle")
            .dialogueId("eric-hello")
            .build();
    Actor geyser =
        Actor.builder()
            .id("geyser-1")
            .kind(ActorKind.GEYSER)
            .position(new Vec2(150f, 60f))
            .facing(Facing.RIGHT)
            .action("erupt")
            .radius(16.5f)
            .build();
    return WorldState.builder()
        .tick(123456789012L)
        .actorById(Map.of(player.id(), player, npc.id(), npc, geyser.id(), geyser))
        .flagValueByName(Map.of("met_eric", 2, "coins", -7))
        .dialogueByPlayerId(Map.of("player-1", new DialogueSession("eric-hello", "ask", "eric")))
        .cutscene(new CutsceneRun("intro", 3, 14))
        .build();
  }

  static List<Event> everyEvent() {
    return List.of(
        new Event.Interacted("player-1", "eric"),
        new Event.FlagChanged("coins", -7),
        new Event.Raised("bell"),
        new Event.Pushed("player-1", "eric"),
        new Event.Said("player-1", "eric", "Hello \"friend\"\n", List.of("Hi", "Bye")),
        new Event.Said(null, "eric", "Everyone hears this", List.of()),
        new Event.DialogueEnded("player-1", "eric-hello"),
        new Event.CutsceneStarted("intro"),
        new Event.CutsceneEnded("intro"));
  }

  static List<Command> everyCommand() {
    return List.of(
        new Command.Move("player-1", 0.5f, -1f),
        new Command.Interact("player-2"),
        new Command.Choose("player-1", 2),
        new Command.Jump("player-1"),
        new Command.Push("player-2"));
  }

  private void assertRoundTrip(Message message) {
    assertEquals(message, codec.decode(codec.encode(message)));
  }

  @Test
  void everyMessageSurvivesARoundTrip() {
    WorldState state = richState();
    assertRoundTrip(new Message.Hello(WireCodec.PROTOCOL_VERSION, "Daniel"));
    assertRoundTrip(new Message.Welcome(WireCodec.PROTOCOL_VERSION, "player-1", state));
    assertRoundTrip(
        new Message.Welcome(WireCodec.PROTOCOL_VERSION, "player-2", WorldState.empty()));
    assertRoundTrip(new Message.Snapshot(state.tick(), state, everyEvent()));
    assertRoundTrip(new Message.Snapshot(0, WorldState.empty(), List.of()));
    assertRoundTrip(new Message.Refused("protocol version 2, expected 1"));
    for (Command command : everyCommand()) {
      assertRoundTrip(new Message.CommandMessage(command));
    }
  }

  @Test
  void equalStatesGiveEqualText() {
    WorldState first = richState();
    WorldState second = first.toBuilder().build();

    assertEquals(
        codec.encode(new Message.Snapshot(1, first, List.of())),
        codec.encode(new Message.Snapshot(1, second, List.of())));
  }

  @Test
  void malformedFramesAreRejected() {
    for (String frame :
        List.of(
            "",
            "[]",
            "5",
            "{not json",
            "{}",
            "{\"type\":\"nope\"}",
            "{\"type\":\"hello\"}",
            "{\"type\":\"command\",\"command\":{\"type\":\"move\",\"playerId\":\"p\",\"dx\":\"x\",\"dy\":0}}",
            "{\"type\":\"command\",\"command\":{\"type\":\"teleport\",\"playerId\":\"p\"}}",
            "{\"type\":\"snapshot\",\"tick\":1,\"state\":{},\"events\":[]}")) {
      assertThrows(ProtocolException.class, () -> codec.decode(frame), frame);
    }
  }
}
