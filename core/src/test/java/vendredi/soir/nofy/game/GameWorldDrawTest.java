package vendredi.soir.nofy.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.entity.Entity;

class GameWorldDrawTest {
  private final List<String> drawn = new ArrayList<>();

  private Entity at(String name, float y) {
    return (Entity)
        Proxy.newProxyInstance(
            Entity.class.getClassLoader(),
            new Class<?>[] {Entity.class},
            (proxy, method, args) ->
                switch (method.getName()) {
                  case "getY" -> y;
                  case "getName" -> name;
                  case "draw" -> drawn.add(name);
                  case "hashCode" -> System.identityHashCode(proxy);
                  case "equals" -> proxy == args[0];
                  default -> throw new UnsupportedOperationException(method.getName());
                });
  }

  @Test
  void groundEntitiesAreDrawnFirstWhateverTheirHeightOrRank() {
    GameWorld world = new GameWorld();
    world.setDepthSorted(true);
    world.addEntity(at("front", 10));
    world.addGroundEntity(at("pool", 80));
    world.addEntity(at("back", 60));

    world.draw(null);

    assertEquals(List.of("pool", "back", "front"), drawn);
  }

  @Test
  void withoutDepthSortingTheListOrderIsKept() {
    GameWorld world = new GameWorld();
    world.addEntity(at("front", 10));
    world.addEntity(at("back", 60));

    world.draw(null);

    assertEquals(List.of("front", "back"), drawn);
  }
}
