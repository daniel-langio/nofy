package vendredi.soir.nofy.lwjgl3.demo.geyser;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.OrthographicCamera;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vendredi.soir.nofy.data.ActionDefinition;
import vendredi.soir.nofy.data.EntityDefinition;
import vendredi.soir.nofy.data.RigDefinition;
import vendredi.soir.nofy.entity.Entity;
import vendredi.soir.nofy.entity.RiggedEntity;
import vendredi.soir.nofy.factory.ActionLoader;
import vendredi.soir.nofy.factory.EntityDefinitionLoader;
import vendredi.soir.nofy.factory.RigLoader;
import vendredi.soir.nofy.factory.SceneLoader;
import vendredi.soir.nofy.game.Game;
import vendredi.soir.nofy.lwjgl3.demo.DemoHelp;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;
import vendredi.soir.nofy.sim.system.ActionSystem;
import vendredi.soir.nofy.sim.system.GeyserSystem;
import vendredi.soir.nofy.sim.system.MovementSystem;
import vendredi.soir.nofy.sim.system.Simulation;

/**
 * A geyser that erupts every four seconds and throws away whoever stands on it, harder the deeper
 * they stand. Nori is yours; Bastien waits at the geyser's edge, so he only gets nudged.
 */
public class GeyserDemo extends Game {
  private static final float[] BOUNDS = {0, 0, 200, 200};
  private static final float TICK_SECONDS = 1f / Simulation.TICKS_PER_SECOND;
  private static final float ZOOM = 0.55f;
  private static final Map<String, String> ENTITY_NAME_BY_ACTOR_ID =
      Map.of("nori", "Nori", "bastien", "Bastien");

  private DemoHelp help;
  private Simulation simulation;
  private WorldState state;
  private Map<String, Entity> entityByName;
  private final Map<String, String> actionByActorId = new HashMap<>();
  private float accumulator;

  @Override
  public void init() {
    help =
        new DemoHelp(
            "./gradlew lwjgl3:runGeyser",
            "Entity-to-entity effect: the geyser pushes away from its centre, harder the deeper you"
                + " stand",
            "WASD/arrows: move   Space: jump   F: push Bastien   (walk onto the geyser centre, then"
                + " its rim)");
    Map<String, ActionDefinition> actions = ActionLoader.loadAll("data/actions");
    Map<String, EntityDefinition> entityDefinitions =
        EntityDefinitionLoader.loadAll("data/entities");
    Map<String, RigDefinition> rigs = RigLoader.loadAll("data/rigs");
    SceneLoader.populate(world, "data/scenes/geyser-scene.json", entityDefinitions, rigs, actions);
    entityByName = new HashMap<>();
    world.getEntities().forEach(entity -> entityByName.put(entity.getName(), entity));

    simulation =
        new Simulation(
            List.of(new MovementSystem(BOUNDS), new ActionSystem(BOUNDS), new GeyserSystem()));
    state =
        WorldState.empty()
            .withActor(character("nori", ActorKind.PLAYER, 60, 70, Facing.RIGHT, 0))
            .withActor(character("bastien", ActorKind.NPC, 122, 70, Facing.LEFT, 0))
            .withActor(character("geyser", ActorKind.GEYSER, 100, 70, Facing.RIGHT, 20));
  }

  private static Actor character(
      String id, ActorKind kind, float x, float y, Facing facing, float radius) {
    return Actor.builder()
        .id(id)
        .kind(kind)
        .position(new Vec2(x, y))
        .facing(facing)
        .action("idle")
        .radius(radius)
        .build();
  }

  @Override
  public void logic() {
    accumulator += Gdx.graphics.getDeltaTime();
    while (accumulator >= TICK_SECONDS) {
      accumulator -= TICK_SECONDS;
      state = simulation.step(state, commandsFromKeys()).state();
    }
    show();
    showGeyser();
    OrthographicCamera camera = (OrthographicCamera) viewport.getCamera();
    camera.position.set(95, 80, 0);
    camera.zoom = ZOOM;
    camera.update();
    super.logic();
  }

  private List<Command> commandsFromKeys() {
    List<Command> commands = new ArrayList<>();
    float dx = axis(Keys.D, Keys.RIGHT) - axis(Keys.A, Keys.LEFT);
    float dy = axis(Keys.W, Keys.UP) - axis(Keys.S, Keys.DOWN);
    if (dx != 0 || dy != 0) {
      commands.add(new Command.Move("nori", dx, dy));
    }
    if (Gdx.input.isKeyJustPressed(Keys.SPACE)) {
      commands.add(new Command.Jump("nori"));
    }
    if (Gdx.input.isKeyJustPressed(Keys.F)) {
      commands.add(new Command.Push("nori"));
    }
    return commands;
  }

  private float axis(int first, int second) {
    return Gdx.input.isKeyPressed(first) || Gdx.input.isKeyPressed(second) ? 1f : 0f;
  }

  /** The pool is as wide as the geyser, and the jet stands on its centre. */
  private void showGeyser() {
    Actor geyser = state.actorById().get("geyser");
    float x = geyser.position().x();
    float y = geyser.position().y();
    Entity pool = entityByName.get("GeyserPool");
    Entity jet = entityByName.get("GeyserJet");
    pool.setPosition(x - pool.getWidth() / 2, y - pool.getHeight() / 2);
    jet.setPosition(x - jet.getWidth() / 2, y);
    jet.play(geyser.action());
  }

  private void show() {
    ENTITY_NAME_BY_ACTOR_ID.forEach(
        (actorId, name) -> {
          Actor actor = state.actorById().get(actorId);
          if (!(entityByName.get(name) instanceof RiggedEntity rigged)) {
            return;
          }
          rigged.setPosition(actor.position().x(), actor.position().y());
          rigged.getClipAnimator().setFacingRight(actor.facing() == Facing.RIGHT);
          if (!actor.action().equals(actionByActorId.put(actorId, actor.action()))) {
            rigged.play(actor.action());
          }
        });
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
