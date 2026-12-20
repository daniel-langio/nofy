package vendredi.soir.nofy.lwjgl3.net;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import vendredi.soir.nofy.sim.net.Transport;
import vendredi.soir.nofy.sim.net.TransportException;

/**
 * Frames over a TCP socket: a 4-byte length, then the UTF-8 text. A reader thread fills the inbox
 * so that {@link #poll()} never blocks the game loop.
 */
public final class TcpTransport implements Transport {
  private static final int MAX_FRAME_BYTES = 1 << 20;

  private final Socket socket;
  private final DataInputStream in;
  private final DataOutputStream out;
  private final Queue<String> inbox = new ConcurrentLinkedQueue<>();
  private volatile boolean open = true;

  private TcpTransport(Socket socket) throws IOException {
    this.socket = socket;
    this.in = new DataInputStream(socket.getInputStream());
    this.out = new DataOutputStream(socket.getOutputStream());
    socket.setTcpNoDelay(true);
  }

  /** Takes over a connected socket, for example one accepted by the host. */
  public static TcpTransport of(Socket socket) {
    try {
      TcpTransport transport = new TcpTransport(socket);
      Thread reader = new Thread(transport::readFrames, "nofy-tcp-reader");
      reader.setDaemon(true);
      reader.start();
      return transport;
    } catch (IOException e) {
      closeQuietly(socket);
      throw new TransportException("cannot use socket", e);
    }
  }

  public static TcpTransport connect(String host, int port) {
    try {
      return of(new Socket(host, port));
    } catch (IOException e) {
      throw new TransportException("cannot connect to " + host + ":" + port, e);
    }
  }

  @Override
  public void send(String frame) {
    if (!open) {
      throw new TransportException("connection closed");
    }
    byte[] bytes = frame.getBytes(StandardCharsets.UTF_8);
    synchronized (out) {
      try {
        out.writeInt(bytes.length);
        out.write(bytes);
        out.flush();
      } catch (IOException e) {
        close();
        throw new TransportException("send failed", e);
      }
    }
  }

  @Override
  public String poll() {
    return inbox.poll();
  }

  @Override
  public boolean isOpen() {
    return open;
  }

  @Override
  public void close() {
    open = false;
    closeQuietly(socket);
  }

  private void readFrames() {
    try {
      while (open) {
        int length = in.readInt();
        if (length < 0 || length > MAX_FRAME_BYTES) {
          return;
        }
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        inbox.add(new String(bytes, StandardCharsets.UTF_8));
      }
    } catch (IOException e) {
      // The peer went away or the socket broke: the connection ends, reported through isOpen().
    } finally {
      close();
    }
  }

  private static void closeQuietly(Socket socket) {
    try {
      socket.close();
    } catch (IOException e) {
      // Already closed or broken: nothing left to release.
    }
  }
}
