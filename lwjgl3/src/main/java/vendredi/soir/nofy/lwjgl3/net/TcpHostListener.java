package vendredi.soir.nofy.lwjgl3.net;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import vendredi.soir.nofy.sim.net.HostServer;
import vendredi.soir.nofy.sim.net.TransportException;

/**
 * Accepts TCP connections on its own thread and holds them until the tick thread hands them to the
 * host with {@link #acceptPending}, so {@link HostServer} stays single threaded.
 */
public final class TcpHostListener {
  private final ServerSocket server;
  private final Queue<TcpTransport> accepted = new ConcurrentLinkedQueue<>();

  /** Listens on the port; 0 picks a free one, see {@link #port()}. */
  public TcpHostListener(int port) {
    try {
      server = new ServerSocket(port);
    } catch (IOException e) {
      throw new TransportException("cannot listen on port " + port, e);
    }
    Thread acceptor = new Thread(this::acceptConnections, "nofy-tcp-accept");
    acceptor.setDaemon(true);
    acceptor.start();
  }

  public int port() {
    return server.getLocalPort();
  }

  /** Call from the tick thread: gives the host every connection accepted since the last call. */
  public void acceptPending(HostServer host) {
    TcpTransport transport;
    while ((transport = accepted.poll()) != null) {
      host.accept(transport);
    }
  }

  public void close() {
    try {
      server.close();
    } catch (IOException e) {
      // Already closed: nothing left to release.
    }
  }

  private void acceptConnections() {
    while (!server.isClosed()) {
      try {
        accepted.add(TcpTransport.of(server.accept()));
      } catch (IOException e) {
        return;
      } catch (TransportException e) {
        // This client could not be set up; keep listening for the next.
      }
    }
  }
}
