package vendredi.soir.nofy.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.data.ExpressionSet;
import vendredi.soir.nofy.data.RigDefinition;
import vendredi.soir.nofy.factory.GameDataJson;

/**
 * Slots without GL: each part gets its own empty region, and a proxy batch records which region
 * each draw call used.
 */
class SlotTest {
  private static final String EXPRESSIONS =
      """
{ "expressions": {
    "calm": { "eyes": "open", "mouth": "smile" },
    "surprised": { "eyes": "wide", "mouth": "o", "brows": "up" },
    "sleepy": { "eyes": "closed", "mouth": "flat", "brows": "low" } } }
""";

  private final Map<TextureRegion, String> pathByRegion = new IdentityHashMap<>();

  @Test
  void defaults_showTheCalmFaceAndTheBaseHand() throws IOException {
    assertEquals(
        List.of(
            "head.png",
            "eyes_open.png",
            "mouth_smile.png",
            "brows_neutral.png",
            "hand_relaxed.png"),
        drawn(entity()));
  }

  @Test
  void setExpression_swapsEachFaceSlotAndDefaultsTheBrowsToNeutral() throws IOException {
    RiggedEntity entity = entity();

    entity.setExpression("surprised");

    assertEquals(
        List.of("head.png", "eyes_wide.png", "mouth_o.png", "brows_up.png", "hand_relaxed.png"),
        drawn(entity));
  }

  @Test
  void setExpression_leavesASlotEmptyWhenItsVariantWasNotExported() throws IOException {
    RiggedEntity entity = entity();

    entity.setExpression("sleepy");

    assertEquals(List.of("head.png", "hand_relaxed.png"), drawn(entity));
  }

  @Test
  void setGesture_replacesTheBaseHandAndAnUnknownGestureBringsItBack() throws IOException {
    RiggedEntity entity = entity();

    entity.setGesture("near", "fist");
    assertEquals(
        List.of(
            "head.png", "eyes_open.png", "mouth_smile.png", "brows_neutral.png", "hand_fist.png"),
        drawn(entity));

    entity.setGesture("near", "relaxed");
    assertEquals("hand_relaxed.png", drawn(entity).get(4));
  }

  @Test
  void unknownExpressionOrHand_failsLoudly() throws IOException {
    RiggedEntity entity = entity();

    assertThrows(IllegalArgumentException.class, () -> entity.setExpression("nope"));
    assertThrows(IllegalArgumentException.class, () -> entity.setGesture("left", "fist"));
  }

  @Test
  void rigWithoutSlots_ignoresExpressionsAndGestures() {
    RigDefinition rig =
        GameDataJson.instance()
            .fromJson(
                RigDefinition.class,
                "{id:t,figureWidth:10,figureHeight:10,bones:[{id:root,pivotX:5,pivotY:5,part:r.png,"
                    + "partWidth:1,partHeight:1}]}");
    RiggedEntity entity = new RiggedEntity("t", rig, 10f, "idle", path -> new TextureRegion());

    entity.setExpressions(GameDataJson.instance().fromJson(ExpressionSet.class, EXPRESSIONS));
    entity.setGesture("near", "fist");

    assertEquals(0, entity.getSlots().size());
  }

  private RiggedEntity entity() throws IOException {
    RigDefinition rig =
        GameDataJson.instance()
            .fromJson(
                RigDefinition.class,
                Files.readString(Path.of("src/test/resources/rigs/slots-test.json")));
    RiggedEntity entity =
        new RiggedEntity(
            "slots",
            rig,
            200f,
            "idle",
            path -> {
              TextureRegion region = new TextureRegion();
              pathByRegion.put(region, path);
              return region;
            });
    entity.setExpressions(GameDataJson.instance().fromJson(ExpressionSet.class, EXPRESSIONS));
    return entity;
  }

  private List<String> drawn(RiggedEntity entity) {
    List<String> paths = new ArrayList<>();
    Batch batch =
        (Batch)
            Proxy.newProxyInstance(
                Batch.class.getClassLoader(),
                new Class<?>[] {Batch.class},
                (proxy, method, args) -> {
                  if (method.getName().equals("draw") && args[0] instanceof TextureRegion region) {
                    paths.add(pathByRegion.get(region));
                  }
                  return null;
                });
    entity.draw(batch);
    return paths;
  }
}
