package vendredi.soir.nofy.sim.net;

/** A frame that is not a valid message of this protocol. */
public class ProtocolException extends RuntimeException {
  public ProtocolException(String message) {
    super(message);
  }

  public ProtocolException(String message, Throwable cause) {
    super(message, cause);
  }
}
