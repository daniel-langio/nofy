package vendredi.soir.nofy.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.entity.Entity;

class DepthOrderTest {
  private static Entity at(String name, float y) {
    return (Entity)
        Proxy.newProxyInstance(
            Entity.class.getClassLoader(),
            new Class<?>[] {Entity.class},
            (proxy, method, args) ->
                switch (method.getName()) {
                  case "getY" -> y;
                  case "getName" -> name;
                  default -> throw new UnsupportedOperationException(method.getName());
                });
  }

  private static List<String> names(List<Entity> entities) {
    return entities.stream().sorted(new DepthOrder()).map(Entity::getName).toList();
  }

  @Test
  void theLowerTheFeetTheLaterTheEntityIsDrawn() {
    assertEquals(
        List.of("far", "middle", "near"),
        names(List.of(at("near", 10), at("far", 90), at("middle", 50))));
  }

  @Test
  void entitiesAtTheSameHeightKeepTheirOrder() {
    assertEquals(List.of("a", "b", "c"), names(List.of(at("a", 40), at("b", 40), at("c", 40))));
  }
}
