package vendredi.soir.nofy.lwjgl3.demo.slots;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.OrthographicCamera;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import vendredi.soir.nofy.data.ActionDefinition;
import vendredi.soir.nofy.data.EntityDefinition;
import vendredi.soir.nofy.data.RigDefinition;
import vendredi.soir.nofy.entity.RiggedEntity;
import vendredi.soir.nofy.factory.ActionLoader;
import vendredi.soir.nofy.factory.CharacterKitLoader;
import vendredi.soir.nofy.factory.EntityDefinitionLoader;
import vendredi.soir.nofy.factory.RigLoader;
import vendredi.soir.nofy.factory.SceneLoader;
import vendredi.soir.nofy.game.Game;
import vendredi.soir.nofy.lwjgl3.demo.DemoHelp;

/** The cast showing faces and hands: Left/Right change the expression, Up/Down the gesture. */
public class SlotsDemo extends Game {
  private DemoHelp help;

  /** Fraction of the 200-unit world that stays in view, so the three characters fill the window. */
  private static final float ZOOM = 0.4f;

  private List<RiggedEntity> cast;
  private List<String> expressions;
  private List<String> gestures;
  private int expression;
  private int gesture;

  public SlotsDemo() {
    super();
  }

  @Override
  public void init() {
    help =
        new DemoHelp(
            "./gradlew lwjgl3:runSlots",
            "Faces and hands drawn from rig slots",
            "Left/Right: expression   Up/Down: hand gesture");
    Map<String, ActionDefinition> actions = ActionLoader.loadAll("data/actions");
    Map<String, EntityDefinition> entityDefinitions =
        EntityDefinitionLoader.loadAll("data/entities");
    Map<String, RigDefinition> rigs = RigLoader.loadAll("data/rigs");
    SceneLoader.populate(world, "data/scenes/slots-scene.json", entityDefinitions, rigs, actions);

    cast =
        world.getEntities().stream()
            .filter(RiggedEntity.class::isInstance)
            .map(RiggedEntity.class::cast)
            .toList();
    expressions =
        new ArrayList<>(CharacterKitLoader.shared().getExpressions().getExpressions().keySet());
    gestures = new ArrayList<>(CharacterKitLoader.shared().getGestures().keySet());
    show();
  }

  @Override
  public void logic() {
    if (Gdx.input.isKeyJustPressed(Keys.RIGHT))
      expression = Math.floorMod(expression + 1, expressions.size());
    if (Gdx.input.isKeyJustPressed(Keys.LEFT))
      expression = Math.floorMod(expression - 1, expressions.size());
    if (Gdx.input.isKeyJustPressed(Keys.UP)) gesture = Math.floorMod(gesture + 1, gestures.size());
    if (Gdx.input.isKeyJustPressed(Keys.DOWN))
      gesture = Math.floorMod(gesture - 1, gestures.size());
    if (Gdx.input.isKeyJustPressed(Keys.RIGHT)
        || Gdx.input.isKeyJustPressed(Keys.LEFT)
        || Gdx.input.isKeyJustPressed(Keys.UP)
        || Gdx.input.isKeyJustPressed(Keys.DOWN)) {
      show();
    }
    OrthographicCamera camera = (OrthographicCamera) viewport.getCamera();
    camera.position.set(90, 82, 0);
    camera.zoom = ZOOM;
    camera.update();
    super.logic();
  }

  private void show() {
    cast.forEach(
        c -> {
          c.setExpression(expressions.get(expression));
          c.setGesture("near", gestures.get(gesture));
          c.setGesture("far", gestures.get(gesture));
        });
    Gdx.graphics.setTitle(
        "Nofy - slots: expression "
            + expressions.get(expression)
            + ", gesture "
            + gestures.get(gesture)
            + " (arrows)");
  }

  @Override
  public void draw() {
    super.draw();
    help.draw();
  }

  @Override
  public void dispose() {
    help.dispose();
    super.dispose();
  }
}
