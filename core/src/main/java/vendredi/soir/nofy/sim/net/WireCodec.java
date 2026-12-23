package vendredi.soir.nofy.sim.net;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.SerializationException;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import vendredi.soir.nofy.sim.command.Command;
import vendredi.soir.nofy.sim.event.Event;
import vendredi.soir.nofy.sim.model.Actor;
import vendredi.soir.nofy.sim.model.ActorKind;
import vendredi.soir.nofy.sim.model.CutsceneRun;
import vendredi.soir.nofy.sim.model.DialogueSession;
import vendredi.soir.nofy.sim.model.Facing;
import vendredi.soir.nofy.sim.model.Vec2;
import vendredi.soir.nofy.sim.model.WorldState;

/**
 * Messages as JSON text, one object per frame, with a "type" discriminator. Objects are written
 * with their keys sorted so that equal values give equal text.
 */
public class WireCodec {
  public static final int PROTOCOL_VERSION = 1;

  public String encode(Message message) {
    StringWriter text = new StringWriter();
    try {
      JsonWriter json = new JsonWriter(text);
      json.setOutputType(JsonWriter.OutputType.json);
      json.object();
      writeMessage(json, message);
      json.pop();
      json.close();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return text.toString();
  }

  public Message decode(String frame) {
    try {
      JsonValue root = new JsonReader().parse(frame);
      if (root == null) {
        throw new ProtocolException("empty frame");
      }
      return readMessage(root);
    } catch (SerializationException | IllegalArgumentException e) {
      throw new ProtocolException("malformed frame: " + e.getMessage(), e);
    }
  }

  private void writeMessage(JsonWriter json, Message message) throws IOException {
    if (message instanceof Message.Hello hello) {
      json.set("type", "hello");
      json.set("protocolVersion", hello.protocolVersion());
      json.set("playerName", hello.playerName());
    } else if (message instanceof Message.Welcome welcome) {
      json.set("type", "welcome");
      json.set("protocolVersion", welcome.protocolVersion());
      json.set("playerId", welcome.playerId());
      json.object("state");
      writeState(json, welcome.snapshot());
      json.pop();
    } else if (message instanceof Message.CommandMessage commandMessage) {
      json.set("type", "command");
      json.object("command");
      writeCommand(json, commandMessage.command());
      json.pop();
    } else if (message instanceof Message.Snapshot snapshot) {
      json.set("type", "snapshot");
      json.set("tick", snapshot.tick());
      json.object("state");
      writeState(json, snapshot.state());
      json.pop();
      json.array("events");
      for (Event event : snapshot.events()) {
        json.object();
        writeEvent(json, event);
        json.pop();
      }
      json.pop();
    } else if (message instanceof Message.Refused refused) {
      json.set("type", "refused");
      json.set("reason", refused.reason());
    }
  }

  private Message readMessage(JsonValue json) {
    String type = json.getString("type");
    return switch (type) {
      case "hello" ->
          new Message.Hello(json.getInt("protocolVersion"), json.getString("playerName"));
      case "welcome" ->
          new Message.Welcome(
              json.getInt("protocolVersion"),
              json.getString("playerId"),
              readState(child(json, "state")));
      case "command" -> new Message.CommandMessage(readCommand(child(json, "command")));
      case "snapshot" -> {
        List<Event> events = new ArrayList<>();
        for (JsonValue event : child(json, "events")) {
          events.add(readEvent(event));
        }
        yield new Message.Snapshot(json.getLong("tick"), readState(child(json, "state")), events);
      }
      case "refused" -> new Message.Refused(json.getString("reason"));
      default -> throw new ProtocolException("unknown message type " + type);
    };
  }

  private void writeCommand(JsonWriter json, Command command) throws IOException {
    json.set("playerId", command.playerId());
    if (command instanceof Command.Move move) {
      json.set("type", "move");
      json.set("dx", move.dx());
      json.set("dy", move.dy());
    } else if (command instanceof Command.Interact) {
      json.set("type", "interact");
    } else if (command instanceof Command.Jump) {
      json.set("type", "jump");
    } else if (command instanceof Command.Push) {
      json.set("type", "push");
    } else if (command instanceof Command.Choose choose) {
      json.set("type", "choose");
      json.set("optionIndex", choose.optionIndex());
    }
  }

  private Command readCommand(JsonValue json) {
    String type = json.getString("type");
    String playerId = json.getString("playerId");
    return switch (type) {
      case "move" -> new Command.Move(playerId, json.getFloat("dx"), json.getFloat("dy"));
      case "interact" -> new Command.Interact(playerId);
      case "jump" -> new Command.Jump(playerId);
      case "push" -> new Command.Push(playerId);
      case "choose" -> new Command.Choose(playerId, json.getInt("optionIndex"));
      default -> throw new ProtocolException("unknown command type " + type);
    };
  }

  private void writeEvent(JsonWriter json, Event event) throws IOException {
    if (event instanceof Event.Interacted interacted) {
      json.set("type", "interacted");
      json.set("playerId", interacted.playerId());
      json.set("actorId", interacted.actorId());
    } else if (event instanceof Event.Pushed pushed) {
      json.set("type", "pushed");
      json.set("pusherId", pushed.pusherId());
      json.set("targetId", pushed.targetId());
    } else if (event instanceof Event.FlagChanged flagChanged) {
      json.set("type", "flagChanged");
      json.set("name", flagChanged.name());
      json.set("value", flagChanged.value());
    } else if (event instanceof Event.Raised raised) {
      json.set("type", "raised");
      json.set("name", raised.name());
    } else if (event instanceof Event.Said said) {
      json.set("type", "said");
      setIfPresent(json, "playerId", said.playerId());
      json.set("actorId", said.actorId());
      json.set("text", said.text());
      json.array("options");
      for (String option : said.options()) {
        json.value(option);
      }
      json.pop();
    } else if (event instanceof Event.DialogueEnded ended) {
      json.set("type", "dialogueEnded");
      json.set("playerId", ended.playerId());
      json.set("dialogueId", ended.dialogueId());
    } else if (event instanceof Event.CutsceneStarted started) {
      json.set("type", "cutsceneStarted");
      json.set("cutsceneId", started.cutsceneId());
    } else if (event instanceof Event.CutsceneEnded ended) {
      json.set("type", "cutsceneEnded");
      json.set("cutsceneId", ended.cutsceneId());
    }
  }

  private Event readEvent(JsonValue json) {
    String type = json.getString("type");
    return switch (type) {
      case "interacted" ->
          new Event.Interacted(json.getString("playerId"), json.getString("actorId"));
      case "pushed" -> new Event.Pushed(json.getString("pusherId"), json.getString("targetId"));
      case "flagChanged" -> new Event.FlagChanged(json.getString("name"), json.getInt("value"));
      case "raised" -> new Event.Raised(json.getString("name"));
      case "said" -> {
        List<String> options = new ArrayList<>();
        for (JsonValue option : child(json, "options")) {
          options.add(option.asString());
        }
        yield new Event.Said(
            json.getString("playerId", null),
            json.getString("actorId"),
            json.getString("text"),
            options);
      }
      case "dialogueEnded" ->
          new Event.DialogueEnded(json.getString("playerId"), json.getString("dialogueId"));
      case "cutsceneStarted" -> new Event.CutsceneStarted(json.getString("cutsceneId"));
      case "cutsceneEnded" -> new Event.CutsceneEnded(json.getString("cutsceneId"));
      default -> throw new ProtocolException("unknown event type " + type);
    };
  }

  private void writeState(JsonWriter json, WorldState state) throws IOException {
    json.set("tick", state.tick());
    json.array("actors");
    for (Actor actor : new TreeMap<>(state.actorById()).values()) {
      json.object();
      json.set("id", actor.id());
      json.set("kind", actor.kind().name());
      json.set("x", actor.position().x());
      json.set("y", actor.position().y());
      json.set("facing", actor.facing().name());
      setIfPresent(json, "action", actor.action());
      setIfPresent(json, "dialogueId", actor.dialogueId());
      json.set("actionTicks", actor.actionTicks());
      json.set("driftX", actor.drift().x());
      json.set("driftY", actor.drift().y());
      json.set("radius", actor.radius());
      json.pop();
    }
    json.pop();
    json.object("flags");
    for (Map.Entry<String, Integer> flag : new TreeMap<>(state.flagValueByName()).entrySet()) {
      json.set(flag.getKey(), flag.getValue());
    }
    json.pop();
    json.array("dialogues");
    for (Map.Entry<String, DialogueSession> entry :
        new TreeMap<>(state.dialogueByPlayerId()).entrySet()) {
      json.object();
      json.set("playerId", entry.getKey());
      json.set("dialogueId", entry.getValue().dialogueId());
      json.set("nodeId", entry.getValue().nodeId());
      json.set("actorId", entry.getValue().actorId());
      json.pop();
    }
    json.pop();
    if (state.cutscene() != null) {
      json.object("cutscene");
      json.set("cutsceneId", state.cutscene().cutsceneId());
      json.set("stepIndex", state.cutscene().stepIndex());
      json.set("stepTick", state.cutscene().stepTick());
      json.pop();
    }
  }

  private WorldState readState(JsonValue json) {
    Map<String, Actor> actors = new HashMap<>();
    for (JsonValue actor : child(json, "actors")) {
      Actor read =
          Actor.builder()
              .id(actor.getString("id"))
              .kind(ActorKind.valueOf(actor.getString("kind")))
              .position(new Vec2(actor.getFloat("x"), actor.getFloat("y")))
              .facing(Facing.valueOf(actor.getString("facing")))
              .action(actor.getString("action", null))
              .dialogueId(actor.getString("dialogueId", null))
              .actionTicks(actor.getInt("actionTicks", 0))
              .drift(new Vec2(actor.getFloat("driftX", 0f), actor.getFloat("driftY", 0f)))
              .radius(actor.getFloat("radius", 0f))
              .build();
      actors.put(read.id(), read);
    }
    Map<String, Integer> flags = new HashMap<>();
    for (JsonValue flag : child(json, "flags")) {
      flags.put(flag.name, flag.asInt());
    }
    Map<String, DialogueSession> dialogues = new HashMap<>();
    for (JsonValue dialogue : child(json, "dialogues")) {
      dialogues.put(
          dialogue.getString("playerId"),
          new DialogueSession(
              dialogue.getString("dialogueId"),
              dialogue.getString("nodeId"),
              dialogue.getString("actorId")));
    }
    JsonValue cutscene = json.get("cutscene");
    return WorldState.builder()
        .tick(json.getLong("tick"))
        .actorById(actors)
        .flagValueByName(flags)
        .dialogueByPlayerId(dialogues)
        .cutscene(
            cutscene == null
                ? null
                : new CutsceneRun(
                    cutscene.getString("cutsceneId"),
                    cutscene.getInt("stepIndex"),
                    cutscene.getInt("stepTick")))
        .build();
  }

  private void setIfPresent(JsonWriter json, String name, String value) throws IOException {
    if (value != null) {
      json.set(name, value);
    }
  }

  private JsonValue child(JsonValue json, String name) {
    JsonValue child = json.get(name);
    if (child == null) {
      throw new ProtocolException("missing " + name);
    }
    return child;
  }
}
