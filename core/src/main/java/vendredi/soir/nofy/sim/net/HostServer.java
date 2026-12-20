package vendredi.soir.nofy.sim.net;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;
import vendredi.soir.nofy.sim.system.Simulation;
import vendredi.soir.nofy.sim.system.StepResult;

/**
 * Owns the world. Each {@link #tick()} reads what the clients sent, steps the simulation once and
 * broadcasts the result. Single threaded: call {@link #accept} and {@link #tick} from one thread.
 */
public class HostServer {
  private final Simulation simulation;
  private final Vec2 spawn;
  private final WireCodec codec = new WireCodec();
  private final List<Connection> connections = new ArrayList<>();
  private WorldState state;
  private int joinedCount;

  public HostServer(Simulation simulation, WorldState initial, Vec2 spawn) {
    this.simulation = simulation;
    this.state = initial;
    this.spawn = spawn;
  }

  public WorldState state() {
    return state;
  }

  /** Starts listening to a client; it joins when its Hello arrives. */
  public void accept(Transport transport) {
    connections.add(new Connection(transport));
  }

  public void tick() {
    List<Command> commands = new ArrayList<>();
    for (Connection connection : List.copyOf(connections)) {
      readFrames(connection);
      if (!connection.transport.isOpen()) {
        drop(connection);
      }
      commands.addAll(connection.pendingCommands);
      if (connection.pendingMove != null) {
        commands.add(connection.pendingMove);
      }
      connection.pendingCommands.clear();
      connection.pendingMove = null;
    }
    StepResult result = simulation.step(state, commands);
    state = result.state();
    Message snapshot = new Message.Snapshot(state.tick(), state, result.events());
    for (Connection connection : List.copyOf(connections)) {
      if (connection.playerId != null) {
        send(connection, snapshot);
      }
    }
  }

  private void readFrames(Connection connection) {
    String frame;
    while (connections.contains(connection) && (frame = connection.transport.poll()) != null) {
      try {
        handle(connection, codec.decode(frame));
      } catch (ProtocolException e) {
        send(connection, new Message.Refused(e.getMessage()));
      }
    }
  }

  private void handle(Connection connection, Message message) {
    if (message instanceof Message.Hello hello) {
      join(connection, hello);
    } else if (message instanceof Message.CommandMessage commandMessage) {
      queue(connection, commandMessage.command());
    }
  }

  private void join(Connection connection, Message.Hello hello) {
    if (connection.playerId != null) {
      return;
    }
    if (hello.protocolVersion() != WireCodec.PROTOCOL_VERSION) {
      send(
          connection,
          new Message.Refused(
              "protocol version "
                  + hello.protocolVersion()
                  + ", expected "
                  + WireCodec.PROTOCOL_VERSION));
      drop(connection);
      return;
    }
    connection.playerId = "player-" + (++joinedCount);
    state =
        state.withActor(
            Actor.builder()
                .id(connection.playerId)
                .kind(ActorKind.PLAYER)
                .position(spawn)
                .facing(Facing.RIGHT)
                .action("idle")
                .build());
    send(connection, new Message.Welcome(WireCodec.PROTOCOL_VERSION, connection.playerId, state));
  }

  // A client may only act as the player it joined as; a Move that is not a number is dropped.
  private void queue(Connection connection, Command command) {
    if (connection.playerId == null || !connection.playerId.equals(command.playerId())) {
      return;
    }
    if (command instanceof Command.Move move) {
      if (Float.isFinite(move.dx()) && Float.isFinite(move.dy())) {
        connection.pendingMove = move;
      }
    } else {
      connection.pendingCommands.add(command);
    }
  }

  private void send(Connection connection, Message message) {
    try {
      connection.transport.send(codec.encode(message));
    } catch (TransportException e) {
      drop(connection);
    }
  }

  private void drop(Connection connection) {
    if (!connections.remove(connection)) {
      return;
    }
    connection.transport.close();
    if (connection.playerId != null) {
      Map<String, Actor> actors = new HashMap<>(state.actorById());
      actors.remove(connection.playerId);
      state = state.toBuilder().actorById(actors).build().withoutDialogue(connection.playerId);
    }
  }

  private static final class Connection {
    private final Transport transport;
    private final List<Command> pendingCommands = new ArrayList<>();
    private String playerId;
    private Command.Move pendingMove;

    private Connection(Transport transport) {
      this.transport = transport;
    }
  }
}
