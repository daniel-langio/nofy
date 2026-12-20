package vendredi.soir.nofy.sim.net;

public interface Transport {
  /** Sends one frame; throws {@link TransportException} when the connection is closed. */
  void send(String frame);

  /** The next received frame, or null when none is waiting. Never blocks. */
  String poll();

  /**
   * False once either side closed or the connection broke; frames already received stay readable.
   */
  boolean isOpen();

  void close();
}
