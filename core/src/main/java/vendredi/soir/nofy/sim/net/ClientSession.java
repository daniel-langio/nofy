package vendredi.soir.nofy.sim.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.WorldState;

/** One player's side of a connection: sends commands, keeps the latest state the host sent. */
public class ClientSession {
  private final Transport transport;
  private final String playerName;
  private final WireCodec codec = new WireCodec();
  private final List<Event> pendingEvents = new ArrayList<>();
  private WorldState latestState = WorldState.empty();
  private String playerId;
  private String refusedReason;

  public ClientSession(Transport transport, String playerName) {
    this.transport = transport;
    this.playerName = playerName;
  }

  public void connect() {
    transport.send(codec.encode(new Message.Hello(WireCodec.PROTOCOL_VERSION, playerName)));
  }

  public void sendCommand(Command command) {
    transport.send(codec.encode(new Message.CommandMessage(command)));
  }

  /** Applies every frame received since the last call. */
  public void poll() {
    String frame;
    while ((frame = transport.poll()) != null) {
      try {
        apply(codec.decode(frame));
      } catch (ProtocolException e) {
        refusedReason = e.getMessage();
      }
    }
  }

  private void apply(Message message) {
    if (message instanceof Message.Welcome welcome) {
      if (welcome.protocolVersion() != WireCodec.PROTOCOL_VERSION) {
        refusedReason = "protocol version " + welcome.protocolVersion();
        return;
      }
      playerId = welcome.playerId();
      latestState = welcome.snapshot();
    } else if (message instanceof Message.Snapshot snapshot) {
      latestState = snapshot.state();
      pendingEvents.addAll(snapshot.events());
    } else if (message instanceof Message.Refused refused) {
      refusedReason = refused.reason();
    }
  }

  public WorldState latestState() {
    return latestState;
  }

  /** The id the host gave this player; null until the host's Welcome arrives. */
  public String playerId() {
    return playerId;
  }

  public Optional<String> refusedReason() {
    return Optional.ofNullable(refusedReason);
  }

  /** The events received since the last call. */
  public List<Event> drainEvents() {
    List<Event> events = List.copyOf(pendingEvents);
    pendingEvents.clear();
    return events;
  }

  public void close() {
    transport.close();
  }
}
