# Game content

Authored game data under `assets/data/game/`, read by the host's simulation (`vendredi.soir.nofy.sim`).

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
