package vendredi.soir.nofy.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.files.FileHandle;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.WorldState;
import vendredi.soir.nofy.sim.net.ClientSession;
import vendredi.soir.nofy.sim.net.HostServer;
import vendredi.soir.nofy.sim.net.LocalTransport;

/** Two players on one host: they talk to Eric, watch his cutscene, and one pushes the other. */
class CoopMvpTest {
  // Gradle runs core tests with the module as working directory.
  private final HostServer host =
      new CoopGameFactory(new FileHandle(new File("../assets/data/game"))).host();
  private final ClientSession first = join("Nori");
  private final ClientSession second = join("Bastien");
  private final List<Event> firstEvents = new ArrayList<>();
  private final List<Event> secondEvents = new ArrayList<>();

  private ClientSession join(String name) {
    LocalTransport.Pair pair = LocalTransport.pair();
    host.accept(pair.hostSide());
    ClientSession session = new ClientSession(pair.clientSide(), name);
    session.connect();
    return session;
  }

  private void tick(int times) {
    for (int i = 0; i < times; i++) {
      host.tick();
      first.poll();
      second.poll();
      firstEvents.addAll(first.drainEvents());
      secondEvents.addAll(second.drainEvents());
    }
  }

  private Actor actor(String id) {
    return host.state().actorById().get(id);
  }

  @Test
  void twoPlayersTalkToEricWatchTheCutsceneAndPushEachOther() {
    tick(2);
    String nori = first.playerId();
    String bastien = second.playerId();

    first.sendCommand(new Command.Move(nori, 1, 0));
    for (int i = 0; i < 40; i++) {
      tick(1);
      first.sendCommand(new Command.Move(nori, 1, 0));
    }
    first.sendCommand(new Command.Interact(nori));
    tick(1);
    assertTrue(
        firstEvents.stream()
            .anyMatch(e -> e instanceof Event.Said said && said.options().contains("Wave back")));

    first.sendCommand(new Command.Choose(nori, 0));
    tick(1);
    assertTrue(firstEvents.contains(new Event.CutsceneStarted("eric-celebrates")));
    tick(400);

    assertTrue(secondEvents.contains(new Event.CutsceneEnded("eric-celebrates")));
    assertEquals(1, host.state().flag("eric_celebrated"));
    assertEquals(100f, actor("eric").position().x(), 0.01f);
    assertEquals(40f, actor("eric").position().y(), 0.01f);

    second.sendCommand(new Command.Push(bastien));
    tick(40);
    assertTrue(
        secondEvents.stream().noneMatch(e -> e instanceof Event.Pushed),
        "Bastien faces right with nobody in front");

    first.sendCommand(new Command.Interact(nori));
    tick(1);
    float gap = actor(nori).position().x() - actor(bastien).position().x();
    for (int i = 0; i < (int) gap - 15; i++) {
      second.sendCommand(new Command.Move(bastien, 1, 0));
      tick(1);
    }
    second.sendCommand(new Command.Push(bastien));
    tick(40);

    assertTrue(firstEvents.contains(new Event.Pushed(bastien, nori)), "both clients see the push");
    assertTrue(secondEvents.contains(new Event.Pushed(bastien, nori)));
    WorldState hostState = host.state();
    assertEquals(hostState, first.latestState());
    assertEquals(hostState, second.latestState());
  }
}
