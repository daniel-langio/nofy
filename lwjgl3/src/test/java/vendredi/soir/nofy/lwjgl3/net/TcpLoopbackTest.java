package vendredi.soir.nofy.lwjgl3.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;
import vendredi.soir.nofy.sim.net.ClientSession;
import vendredi.soir.nofy.sim.net.HostServer;
import vendredi.soir.nofy.sim.system.SimSystem;
import vendredi.soir.nofy.sim.system.Simulation;
import vendredi.soir.nofy.sim.system.StepResult;

class TcpLoopbackTest {
  private static final Vec2 SPAWN = new Vec2(10, 10);

  private static final SimSystem MOVEMENT =
      (state, commands, eventsSoFar) -> {
        WorldState current = state;
        for (Command command : commands) {
          if (command instanceof Command.Move move
              && current.actorById().containsKey(move.playerId())) {
            Actor actor = current.actorById().get(move.playerId());
            current =
                current.withActor(
                    actor.toBuilder()
                        .position(actor.position().plus(new Vec2(move.dx(), move.dy())))
                        .build());
          }
        }
        return new StepResult(current, List.of());
      };

  @Test
  @Timeout(20)
  void aClientJoinsAndMovesOverTcp() throws InterruptedException {
    HostServer host = new HostServer(new Simulation(List.of(MOVEMENT)), WorldState.empty(), SPAWN);
    TcpHostListener listener = new TcpHostListener(0);
    ClientSession client =
        new ClientSession(TcpTransport.connect("127.0.0.1", listener.port()), "Nori");
    try {
      client.connect();
      untilTrue(host, listener, client, () -> client.playerId() != null);

      client.sendCommand(new Command.Move(client.playerId(), 1, 0));
      untilTrue(
          host,
          listener,
          client,
          () -> {
            Actor actor = client.latestState().actorById().get(client.playerId());
            return actor != null && actor.position().equals(new Vec2(SPAWN.x() + 1, SPAWN.y()));
          });

      assertNotNull(host.state().actorById().get("player-1"));
      assertEquals(host.state().actorById().keySet(), client.latestState().actorById().keySet());
    } finally {
      client.close();
      listener.close();
    }
  }

  @Test
  @Timeout(20)
  void aClosedClientIsRemovedFromTheWorld() throws InterruptedException {
    HostServer host = new HostServer(new Simulation(List.of(MOVEMENT)), WorldState.empty(), SPAWN);
    TcpHostListener listener = new TcpHostListener(0);
    ClientSession client =
        new ClientSession(TcpTransport.connect("127.0.0.1", listener.port()), "Nori");
    try {
      client.connect();
      untilTrue(host, listener, client, () -> client.playerId() != null);

      client.close();
      untilTrue(host, listener, client, () -> host.state().actorById().isEmpty());
    } finally {
      listener.close();
    }
  }

  // Ticks the host and polls the client until the condition holds; the Timeout bounds the wait.
  private void untilTrue(
      HostServer host, TcpHostListener listener, ClientSession client, BooleanSupplier condition)
      throws InterruptedException {
    while (!condition.getAsBoolean()) {
      listener.acceptPending(host);
      host.tick();
      client.poll();
      Thread.sleep(5);
    }
  }
}
