# Game content

Authored game content lives under `assets/data/game/` and is read by the host's simulation (see [ADR 0004](adr/0004-online-coop-server-authoritative.md)). Clients never read it to decide anything: they only present the events the host sends.

## Dialogues and rules

### Dialogues

One file per dialogue, `assets/data/game/dialogues/<id>.json`. Each player has an independent session: two players can talk to the same NPC at once, each at their own node.

```json
{
  "id": "eric-greeting",
  "start": "hello",
  "nodes": {
    "hello": {
      "speaker": "eric",
      "text": "Hi! Do you want to see me jump?",
      "options": [
        {
          "text": "Wave back",
          "conditions": [{ "flag": "eric_friend", "op": "eq", "value": 0 }],
          "effects": [
            { "type": "setFlag", "name": "eric_friend", "value": 1 },
            { "type": "raise", "name": "eric_befriended" }
          ],
          "next": "thanks"
        },
        { "text": "Ignore", "next": null }
      ]
    },
    "thanks": { "speaker": "eric", "text": "Yay! Watch this!" }
  }
}
```

| field | meaning |
|---|---|
| `id`, `start` | the dialogue id (the NPC's `dialogueId` refers to it) and the first node |
| node `speaker` | the actor shown as speaking; omitted, it is the NPC that was talked to |
| node `text` | the line |
| node `options` | choices offered with the line; none means the line is simply read |
| node `next` | the node after a line without options; missing or `null` ends the dialogue |
| node `effects` | applied when the node is entered |
| option `text` | what the player picks |
| option `conditions` | the option is offered only when all hold; omitted, always |
| option `effects` | applied when the option is chosen, before moving on |
| option `next` | the node after the choice; missing or `null` ends the dialogue |

How a player drives it:

- **Interact** next to an NPC that has a `dialogueId` (within 20 world units) starts the dialogue at `start`. Interact does nothing during a cutscene.
- **Choose(n)** picks the n-th option, counting only the options whose conditions hold, from 0. An index out of range is ignored.
- A line **without options** advances on Interact or Choose(0); at its end (`next` missing) the dialogue ends with `DialogueEnded`.
- A player in a dialogue, or during a cutscene, does not walk.

### Rules

`assets/data/game/rules.json`:

```json
{
  "rules": [
    {
      "id": "eric-celebrates",
      "on": "eric_befriended",
      "once": true,
      "conditions": [{ "flag": "eric_friend", "op": "ge", "value": 1 }],
      "effects": [{ "type": "startCutscene", "cutsceneId": "eric-celebrates" }]
    }
  ]
}
```

| field | meaning |
|---|---|
| `id` | unique; the flag `rule:<id>` records that a `once` rule has fired |
| `on` | a raised event name (`raise` effect), or `flag:<name>` for a flag that changed |
| `conditions` | all must hold when the event happens; omitted, none |
| `effects` | applied when the rule fires |
| `once` | fire a single time per world; default `false` |

A rule fires at most once per tick. A rule reacts to the events that dialogues emitted earlier in the same tick; events its effects cause trigger further rules in the same tick (each rule at most once).

### Effects

| `type` | fields | does |
|---|---|---|
| `setFlag` | `name`, `value` | sets a flag; emits `FlagChanged` |
| `addFlag` | `name`, `amount` | adds to a flag (a missing flag is 0); emits `FlagChanged` |
| `raise` | `name` | emits a named event that rules can match |
| `startCutscene` | `cutsceneId` | starts the cutscene if none is playing |

### Conditions

`{ "flag": "<name>", "op": "eq|ne|gt|ge|lt|le", "value": <int> }`. A flag that was never set is 0.

## Cutscenes

One file per cutscene, `assets/data/game/cutscenes/<id>.json`, loaded by `CutsceneLoader`. A cutscene is a list of steps the host runs one after another; clients see only the resulting state and events, so every player gets the same sequence. Players cannot move while one plays.

```json
{
  "id": "eric-celebrates",
  "steps": [
    { "type": "moveTo", "actor": "eric", "x": 100, "y": 40, "speed": 40 },
    { "type": "say", "actor": "eric", "text": "You waved! Come play!", "ticks": 90 },
    { "type": "play", "actor": "eric", "action": "hop-and-wave", "ticks": 130 },
    { "type": "do", "effect": { "type": "setFlag", "name": "eric_celebrated", "value": 1 } }
  ]
}
```

| step | fields | what it does |
|---|---|---|
| `moveTo` | `actor`, `x`, `y`, `speed` | walks at `speed` world units per second, facing the way it travels (`walk` action), snaps on arrival (`idle`) |
| `say` | `actor`, `text`, `ticks` | everyone sees the line for `ticks` ticks (30 per second) |
| `wait` | `ticks` | holds |
| `face` | `actor`, `facing` (`left`/`right`) | turns the actor |
| `play` | `actor`, `action`, `ticks` | sets the action (a clip or animation id) for `ticks` ticks, then `idle` |
| `do` | `effect` | applies an effect |

Effects: `setFlag` (`name`, `value`), `addFlag` (`name`, `amount`), `raise` (`name`), `startCutscene` (`cutsceneId`, ignored while a cutscene plays).

A step naming an unknown actor is skipped. A cutscene id with no definition ends at once. The cutscene is over after its last step, which raises `CutsceneEnded`.

## Jump and push

A free player sends `Jump` or `Push` and plays the `jump` (44 ticks) or `push` (30 ticks) clip, taking no other input until it ends. The push lands when the arms are fully extended (tick 10): the nearest actor within 30 units in front of the pusher, inside a 60 degree cone to each side, plays `pushed` (40 ticks) and is shoved 16 units away from the pusher. The host emits `Pushed(pusherId, targetId)`. Nothing starts during a cutscene, and an actor in a dialogue can neither act nor be pushed.
