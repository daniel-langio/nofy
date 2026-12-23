package vendredi.soir.nofy.lwjgl3.demo.coop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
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
import vendredi.soir.nofy.lwjgl3.net.TcpHostListener;
import vendredi.soir.nofy.lwjgl3.net.TcpTransport;
import vendredi.soir.nofy.sim.CoopGameFactory;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.net.ClientSession;
import vendredi.soir.nofy.sim.net.HostServer;
import vendredi.soir.nofy.sim.net.LocalTransport;
import vendredi.soir.nofy.sim.system.Simulation;

/**
 * Online co-op preview. The host owns the world and also plays through a local client; other
 * instances join it over TCP. WASD or arrows walk, Space jumps, F pushes the nearest actor in
 * front, E talks to an NPC and advances a line, 1-9 picks an answer.
 */
public class CoopDemo extends Game {
  private DemoHelp help;

  /** Set by the launcher before the game is built: join "host:port", or host on port. */
  static String joinAddress;

  static int hostPort = 7777;

  private static final String SCENE_FILE = "data/scenes/coop-scene.json";
  private static final List<String> PLAYER_ENTITIES = List.of("Nori", "Bastien");
  private static final float TICK_SECONDS = 1f / Simulation.TICKS_PER_SECOND;
  private static final int[] ANSWER_KEYS = {
    Keys.NUM_1,
    Keys.NUM_2,
    Keys.NUM_3,
    Keys.NUM_4,
    Keys.NUM_5,
    Keys.NUM_6,
    Keys.NUM_7,
    Keys.NUM_8,
    Keys.NUM_9
  };

  private HostServer host;
  private TcpHostListener listener;
  private ClientSession session;
  private BitmapFont font;
  private Map<String, Entity> entityByName;
  private final Map<String, String> actionByActorId = new HashMap<>();
  private float accumulator;
  private String line = "";

  @Override
  public void init() {
    help =
        new DemoHelp(
            "./gradlew lwjgl3:runCoop",
            "Online co-op: host-authoritative sim, dialogue, cutscene, jump and push",
            "WASD/arrows: move   Space: jump   F: push   E: talk to Eric   1-9: choose an answer",
            "Join a host: ./gradlew lwjgl3:runCoop -PcoopArgs=HOST:7777");
    Map<String, ActionDefinition> actions = ActionLoader.loadAll("data/actions");
    Map<String, EntityDefinition> entityDefinitions =
        EntityDefinitionLoader.loadAll("data/entities");
    Map<String, RigDefinition> rigs = RigLoader.loadAll("data/rigs");
    SceneLoader.populate(world, SCENE_FILE, entityDefinitions, rigs, actions);
    entityByName = new HashMap<>();
    world.getEntities().forEach(entity -> entityByName.put(entity.getName(), entity));
    font = new BitmapFont();
    font.getData().setScale(0.28f);
    font.setUseIntegerPositions(false);

    if (joinAddress == null) {
      host = new CoopGameFactory(new FileHandle("data/game")).host();
      listener = new TcpHostListener(hostPort);
      LocalTransport.Pair pair = LocalTransport.pair();
      host.accept(pair.hostSide());
      session = new ClientSession(pair.clientSide(), "host");
    } else {
      String[] address = joinAddress.split(":");
      session =
          new ClientSession(
              TcpTransport.connect(address[0], Integer.parseInt(address[1])), "guest");
    }
    session.connect();
  }

  @Override
  public void logic() {
    accumulator += Gdx.graphics.getDeltaTime();
    while (accumulator >= TICK_SECONDS) {
      accumulator -= TICK_SECONDS;
      sendInput();
      if (host != null) {
        listener.acceptPending(host);
        host.tick();
      }
    }
    session.poll();
    session.drainEvents().forEach(this::present);
    show();
    super.logic();
  }

  private void sendInput() {
    String me = session.playerId();
    if (me == null) {
      return;
    }
    float dx = axis(Keys.D, Keys.RIGHT) - axis(Keys.A, Keys.LEFT);
    float dy = axis(Keys.W, Keys.UP) - axis(Keys.S, Keys.DOWN);
    if (dx != 0 || dy != 0) {
      session.sendCommand(new Command.Move(me, dx, dy));
    }
    if (Gdx.input.isKeyJustPressed(Keys.SPACE)) {
      session.sendCommand(new Command.Jump(me));
    }
    if (Gdx.input.isKeyJustPressed(Keys.F)) {
      session.sendCommand(new Command.Push(me));
    }
    if (Gdx.input.isKeyJustPressed(Keys.E)) {
      session.sendCommand(new Command.Interact(me));
    }
    for (int i = 0; i < ANSWER_KEYS.length; i++) {
      if (Gdx.input.isKeyJustPressed(ANSWER_KEYS[i])) {
        session.sendCommand(new Command.Choose(me, i));
      }
    }
  }

  private float axis(int first, int second) {
    return Gdx.input.isKeyPressed(first) || Gdx.input.isKeyPressed(second) ? 1f : 0f;
  }

  private void present(Event event) {
    String me = session.playerId();
    if (event instanceof Event.Said said
        && (said.playerId() == null || said.playerId().equals(me))) {
      StringBuilder text = new StringBuilder(said.actorId() + ": " + said.text());
      for (int i = 0; i < said.options().size(); i++) {
        text.append("\n  ").append(i + 1).append(") ").append(said.options().get(i));
      }
      line = text.toString();
    } else if (event instanceof Event.DialogueEnded ended && ended.playerId().equals(me)
        || event instanceof Event.CutsceneEnded) {
      line = "";
    }
  }

  private void show() {
    for (Actor actor : session.latestState().actorById().values()) {
      if (actor.kind() == ActorKind.GEYSER) {
        showGeyser(actor);
        continue;
      }
      Entity entity = entityByName.get(entityName(actor));
      if (!(entity instanceof RiggedEntity rigged)) {
        continue;
      }
      rigged.setPosition(actor.position().x(), actor.position().y());
      rigged.getClipAnimator().setFacingRight(actor.facing() == Facing.RIGHT);
      if (!actor.action().equals(actionByActorId.put(actor.id(), actor.action()))) {
        rigged.play(actor.action());
      }
    }
  }

  /** The pool is as wide as the geyser, and the jet stands on its centre. */
  private void showGeyser(Actor geyser) {
    Entity pool = entityByName.get("GeyserPool");
    Entity jet = entityByName.get("GeyserJet");
    pool.setPosition(
        geyser.position().x() - pool.getWidth() / 2, geyser.position().y() - pool.getHeight() / 2);
    jet.setPosition(geyser.position().x() - jet.getWidth() / 2, geyser.position().y());
    jet.play(geyser.action());
  }

  private String entityName(Actor actor) {
    if (actor.id().equals("eric")) {
      return "Eric";
    }
    int index = Integer.parseInt(actor.id().substring(actor.id().lastIndexOf('-') + 1)) - 1;
    return PLAYER_ENTITIES.get(index % PLAYER_ENTITIES.size());
  }

  @Override
  public void draw() {
    super.draw();
    help.draw();
    if (line.isEmpty()) {
      return;
    }
    spriteBatch.begin();
    font.draw(spriteBatch, line, 6, 36);
    spriteBatch.end();
  }

  @Override
  public void dispose() {
    session.close();
    if (listener != null) {
      listener.close();
    }
    font.dispose();
    help.dispose();
    super.dispose();
  }
}
