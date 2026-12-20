package vendredi.soir.nofy.sim.net;

/** A frame could not be sent because the connection is closed or broken. */
public class TransportException extends RuntimeException {
  public TransportException(String message) {
    super(message);
  }

  public TransportException(String message, Throwable cause) {
    super(message, cause);
  }
}
