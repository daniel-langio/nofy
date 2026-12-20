package vendredi.soir.nofy.sim.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;
import vendredi.soir.nofy.sim.system.SimSystem;
import vendredi.soir.nofy.sim.system.Simulation;
import vendredi.soir.nofy.sim.system.StepResult;

class OnlineSessionTest {
  private static final Vec2 SPAWN = new Vec2(10, 10);

  // Moves each player by its clamped direction, one world unit per tick.
  private static final SimSystem MOVEMENT =
      (state, commands, eventsSoFar) -> {
        WorldState current = state;
        for (Command command : commands) {
          if (command instanceof Command.Move move
              && current.actorById().containsKey(move.playerId())) {
            Actor actor = current.actorById().get(move.playerId());
            float dx = Math.max(-1, Math.min(1, move.dx()));
            float dy = Math.max(-1, Math.min(1, move.dy()));
            current =
                current.withActor(
                    actor.toBuilder().position(actor.position().plus(new Vec2(dx, dy))).build());
          }
        }
        return new StepResult(current, List.of());
      };

  private final WireCodec codec = new WireCodec();

  private HostServer newHost() {
    return new HostServer(new Simulation(List.of(MOVEMENT)), WorldState.empty(), SPAWN);
  }

  private ClientSession join(HostServer host, String name) {
    LocalTransport.Pair pair = LocalTransport.pair();
    host.accept(pair.hostSide());
    ClientSession client = new ClientSession(pair.clientSide(), name);
    client.connect();
    return client;
  }

  private void round(HostServer host, ClientSession... clients) {
    host.tick();
    for (ClientSession client : clients) {
      client.poll();
    }
  }

  @Test
  void clientsJoinAndShareTheHostsStateEveryTick() {
    HostServer host = newHost();
    ClientSession first = join(host, "Nori");
    ClientSession second = join(host, "Bastien");

    round(host, first, second);

    assertEquals("player-1", first.playerId());
    assertEquals("player-2", second.playerId());
    for (int tick = 0; tick < 20; tick++) {
      first.sendCommand(new Command.Move("player-1", 1, 0));
      second.sendCommand(new Command.Move("player-2", 0, -1));
      round(host, first, second);

      assertEquals(host.state(), first.latestState());
      assertEquals(host.state(), second.latestState());
    }
    assertEquals(
        new Vec2(SPAWN.x() + 20, SPAWN.y()),
        first.latestState().actorById().get("player-1").position());
    assertEquals(
        new Vec2(SPAWN.x(), SPAWN.y() - 20),
        second.latestState().actorById().get("player-2").position());
  }

  @Test
  void aHelloOfAnotherVersionIsRefusedAndNotJoined() {
    HostServer host = newHost();
    LocalTransport.Pair pair = LocalTransport.pair();
    host.accept(pair.hostSide());
    pair.clientSide().send(codec.encode(new Message.Hello(WireCodec.PROTOCOL_VERSION + 1, "Old")));

    host.tick();

    Message reply = codec.decode(pair.clientSide().poll());
    assertInstanceOf(Message.Refused.class, reply);
    assertTrue(host.state().actorById().isEmpty());
    assertFalse(pair.hostSide().isOpen());
  }

  @Test
  void conflictingMovesResolveTheSameWayEveryRun() {
    WorldState first = conflictingMovesRun();

    assertEquals(first, conflictingMovesRun());
    assertEquals(
        new Vec2(SPAWN.x() - 1, SPAWN.y() + 1), first.actorById().get("player-1").position());
    assertEquals(new Vec2(SPAWN.x() + 1, SPAWN.y()), first.actorById().get("player-2").position());
  }

  private WorldState conflictingMovesRun() {
    HostServer host = newHost();
    ClientSession first = join(host, "Nori");
    ClientSession second = join(host, "Bastien");
    round(host, first, second);

    first.sendCommand(new Command.Move("player-1", 1, 0));
    first.sendCommand(new Command.Move("player-1", -1, 1));
    first.sendCommand(new Command.Move("player-2", 9, 9));
    second.sendCommand(new Command.Move("player-2", 1, 0));
    round(host, first, second);

    assertEquals(host.state(), first.latestState());
    assertEquals(host.state(), second.latestState());
    return host.state();
  }

  @Test
  void aMoveThatIsNotANumberIsDropped() {
    HostServer host = newHost();
    ClientSession client = join(host, "Nori");
    round(host, client);

    client.sendCommand(new Command.Move("player-1", Float.POSITIVE_INFINITY, 0));
    round(host, client);

    assertEquals(SPAWN, client.latestState().actorById().get("player-1").position());
  }

  @Test
  void commandsFromAConnectionThatHasNotJoinedAreIgnored() {
    HostServer host = newHost();
    LocalTransport.Pair pair = LocalTransport.pair();
    host.accept(pair.hostSide());
    pair.clientSide()
        .send(codec.encode(new Message.CommandMessage(new Command.Move("player-1", 1, 0))));

    host.tick();

    assertTrue(host.state().actorById().isEmpty());
  }

  @Test
  void aMalformedFrameIsAnsweredWithRefusedAndTheConnectionStays() {
    HostServer host = newHost();
    LocalTransport.Pair pair = LocalTransport.pair();
    host.accept(pair.hostSide());
    pair.clientSide().send("{not json");

    host.tick();

    assertInstanceOf(Message.Refused.class, codec.decode(pair.clientSide().poll()));
    assertTrue(pair.hostSide().isOpen());
  }

  @Test
  void aClosedConnectionRemovesItsPlayer() {
    HostServer host = newHost();
    ClientSession first = join(host, "Nori");
    ClientSession second = join(host, "Bastien");
    round(host, first, second);
    assertEquals(2, host.state().actorById().size());

    second.close();
    round(host, first);

    assertEquals(1, host.state().actorById().size());
    assertNotNull(host.state().actorById().get("player-1"));
    assertEquals(host.state(), first.latestState());
  }

  @Test
  void eventsReachEveryClientOnce() {
    SimSystem raiser =
        (state, commands, eventsSoFar) ->
            new StepResult(
                state, state.tick() == 1 ? List.of(new Event.Raised("bell")) : List.of());
    HostServer host = new HostServer(new Simulation(List.of(raiser)), WorldState.empty(), SPAWN);
    ClientSession first = join(host, "Nori");
    ClientSession second = join(host, "Bastien");
    List<Event> heard = new ArrayList<>();

    for (int tick = 0; tick < 4; tick++) {
      round(host, first, second);
      heard.addAll(first.drainEvents());
    }

    assertEquals(List.of(new Event.Raised("bell")), heard);
    assertEquals(List.of(new Event.Raised("bell")), second.drainEvents());
    assertTrue(second.drainEvents().isEmpty());
  }
}
