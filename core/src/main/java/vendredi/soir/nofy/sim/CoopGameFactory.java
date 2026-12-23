package vendredi.soir.nofy.sim;

import com.badlogic.gdx.files.FileHandle;
import java.util.List;
import java.util.Map;
import vendredi.soir.nofy.sim.content.Content;
import vendredi.soir.nofy.sim.content.CutsceneDefinition;
import vendredi.soir.nofy.sim.content.load.CutsceneLoader;
import vendredi.soir.nofy.sim.content.load.DialogueLoader;
import vendredi.soir.nofy.sim.content.load.RuleLoader;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;
import vendredi.soir.nofy.sim.net.HostServer;
import vendredi.soir.nofy.sim.system.ActionSystem;
import vendredi.soir.nofy.sim.system.CutsceneSystem;
import vendredi.soir.nofy.sim.system.DialogueSystem;
import vendredi.soir.nofy.sim.system.EffectApplier;
import vendredi.soir.nofy.sim.system.GeyserSystem;
import vendredi.soir.nofy.sim.system.InteractionSystem;
import vendredi.soir.nofy.sim.system.MovementSystem;
import vendredi.soir.nofy.sim.system.RuleSystem;
import vendredi.soir.nofy.sim.system.Simulation;

/** Assembles the co-op game from the content under assets/data/game. */
public class CoopGameFactory {
  private static final float[] BOUNDS = {0, 0, 200, 200};
  private static final Vec2 SPAWN = new Vec2(60, 100);

  private final Content content;

  /** gameDir holds dialogues/, cutscenes/ and rules.json. */
  public CoopGameFactory(FileHandle gameDir) {
    Map<String, CutsceneDefinition> cutsceneById = new java.util.HashMap<>();
    for (FileHandle file : gameDir.child("cutscenes").list(".json")) {
      CutsceneDefinition cutscene = CutsceneLoader.load(file);
      cutsceneById.put(cutscene.id(), cutscene);
    }
    this.content =
        new Content(
            new DialogueLoader().loadAll(gameDir.child("dialogues")),
            cutsceneById,
            new RuleLoader().load(gameDir.child("rules.json")));
  }

  public Simulation simulation() {
    EffectApplier effects = new EffectApplier();
    return new Simulation(
        List.of(
            new MovementSystem(BOUNDS),
            new ActionSystem(BOUNDS),
            new GeyserSystem(),
            new InteractionSystem(),
            new DialogueSystem(content, effects),
            new RuleSystem(content, effects),
            new CutsceneSystem(content, effects)));
  }

  public WorldState initialWorld() {
    return WorldState.empty()
        .withActor(
            Actor.builder()
                .id("eric")
                .kind(ActorKind.NPC)
                .position(new Vec2(110, 100))
                .facing(Facing.LEFT)
                .action("idle")
                .dialogueId("eric-greeting")
                .build())
        .withActor(
            Actor.builder()
                .id("geyser-1")
                .kind(ActorKind.GEYSER)
                .position(new Vec2(150, 60))
                .facing(Facing.RIGHT)
                .action("idle")
                .radius(16)
                .build());
  }

  public HostServer host() {
    return new HostServer(simulation(), initialWorld(), SPAWN);
  }
}
