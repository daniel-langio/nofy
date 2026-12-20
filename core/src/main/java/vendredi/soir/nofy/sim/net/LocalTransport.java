package vendredi.soir.nofy.sim.net;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** An in-memory connection between a host and a client in the same process. */
public final class LocalTransport implements Transport {
  public record Pair(Transport hostSide, Transport clientSide) {}

  private final Queue<String> inbox = new ConcurrentLinkedQueue<>();
  private volatile boolean open = true;
  private LocalTransport peer;

  private LocalTransport() {}

  public static Pair pair() {
    LocalTransport host = new LocalTransport();
    LocalTransport client = new LocalTransport();
    host.peer = client;
    client.peer = host;
    return new Pair(host, client);
  }

  @Override
  public void send(String frame) {
    if (!open || !peer.open) {
      throw new TransportException("connection closed");
    }
    peer.inbox.add(frame);
  }

  @Override
  public String poll() {
    return inbox.poll();
  }

  @Override
  public boolean isOpen() {
    return open && peer.open;
  }

  @Override
  public void close() {
    open = false;
    peer.open = false;
  }
}
