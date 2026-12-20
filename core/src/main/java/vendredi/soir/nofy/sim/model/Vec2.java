package vendredi.soir.nofy.sim.model;

public record Vec2(float x, float y) {
  public static final Vec2 ZERO = new Vec2(0, 0);

  public Vec2 plus(Vec2 other) {
    return new Vec2(x + other.x, y + other.y);
  }

  public Vec2 scaled(float factor) {
    return new Vec2(x * factor, y * factor);
  }

  public float distanceTo(Vec2 other) {
    return (float) Math.hypot(other.x - x, other.y - y);
  }
}
