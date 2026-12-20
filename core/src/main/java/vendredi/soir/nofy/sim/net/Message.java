package vendredi.soir.nofy.sim.net;

import java.util.List;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.WorldState;

/** What a client and the host say to each other, one {@link WireCodec} frame each. */
public sealed interface Message {
  record Hello(int protocolVersion, String playerName) implements Message {}

  record Welcome(int protocolVersion, String playerId, WorldState snapshot) implements Message {}

  record CommandMessage(Command command) implements Message {}

  record Snapshot(long tick, WorldState state, List<Event> events) implements Message {
    public Snapshot {
      events = List.copyOf(events);
    }
  }

  record Refused(String reason) implements Message {}
}
