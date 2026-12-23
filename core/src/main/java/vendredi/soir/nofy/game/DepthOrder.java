package vendredi.soir.nofy.game;

import java.util.Comparator;
import vendredi.soir.nofy.entity.Entity;

/**
 * Orders entities back to front for a top-down view: the lower an entity's feet, the closer it is
 * to the viewer, so it is drawn later and covers the entities behind it. Entities at the same
 * height keep their relative order.
 */
public class DepthOrder implements Comparator<Entity> {
  @Override
  public int compare(Entity first, Entity second) {
    return Float.compare(second.getY(), first.getY());
  }
}
