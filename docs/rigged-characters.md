# Rigged characters

A sprite entity is one image playing one flipbook at a time. A **rigged** entity is a bone hierarchy
where each bone draws its own body part, so the parts move independently — which is what a person
needs: an arm that swings while the head stays level.

Arnold is the first one. Everything below uses him as the worked example.

## Describing one

Three files, no Java:

```
assets-src/characters/arnold/       # source art, committed
  rig.json                          #   bone hierarchy + pivots, from the rig kit
  parts/NN_*.svg                    #   one SVG per body part
assets/data/entities/arnold.json    # the entity definition
assets/data/scenes/arnold-scene.json
```

The entity definition needs only a rig and a height:

```json
{
  "id": "arnold",
  "rigId": "arnold",
  "height": 24,
  "defaultActionId": "idle"
}
```

`rigId` is what makes an entity rigged; without it the entity is built from sprite-sheet animations
as before. `width` is ignored — a character's width follows from its own proportions once scaled to
`height`. Scene instances reference it exactly like any other entity.

## Building the assets

```sh
tools/build-character.sh arnold [--scale 0.5]
```

This rasterizes each part SVG, trims it to its opaque bounds, and writes
`assets/sprites/characters/arnold/*.png` plus the runtime rig at `assets/data/rigs/arnold.json`.
Re-run it after editing any part SVG.

Trimming is not an optimization, it is required. Source parts are *full-canvas and pre-aligned* —
every part is a whole 2048×2048 image with the art sitting wherever it belongs — so shipping them
untrimmed would cost around 270 MB of VRAM for one character. Trimmed, Arnold is 68 KB.

`--scale` changes only image resolution. Every coordinate in the generated rig stays in source
canvas units, so re-rasterizing at a different scale never invalidates the rig.

**Outputs are committed.** The script needs `rsvg-convert` and Python Pillow, which CI does not have.

## Coordinate conventions

This is the part that is easy to get wrong, so it is worth stating plainly:

| | space |
|---|---|
| `rig.json`, and everything in it | canvas units, **y-down**, origin top-left |
| Everything after the `RiggedEntity` constructor | world units, **y-up**, origin at the entity's lower-left |

`RiggedEntity` performs that conversion **exactly once**, scaling by
`height / figureHeight` — where `figureHeight` is the character's actual opaque extent, not the
canvas, which is mostly empty.

Bone rotation is degrees counter-clockwise, relative to the parent.

## Two rules the implementation depends on

**Draw order is the rig's flat `z` list, never the bone tree.** The far arm draws *behind* the torso
and the near arm *in front*, though both are children of the same bone. A recursive depth-first draw
puts both arms on the same side and the character looks broken. `z` comes from each part's file-number
prefix, which is the order the art was authored in.

**Bones carry rotation and uniform scale only.** A parent's non-uniform scale combined with a rotated
child produces shear, and `Batch.draw` offers scale-then-rotate — five degrees of freedom where a
general affine needs six. Supporting it means leaving `SpriteBatch` for `PolygonSpriteBatch` or
hand-built vertices.

A rigged entity's collision box is a logical box from the rig's figure bounds, deliberately *not* the
posed art's extent — bounds that followed swinging limbs would make solid entities jitter apart.

## Previewing

```sh
./gradlew lwjgl3:runArnold       # bind pose, one shoulder swinging
./gradlew lwjgl3:runArnoldWalk   # walking under keyboard control
./gradlew lwjgl3:runCast         # Nori, Bastien, Eric: keys 1-0 poses, H clip, F flip
```

At rest Arnold stands in the rig's bind pose, which should match the rig kit's own preview render.
`runArnold` swings one shoulder so the forearm and hand visibly follow it.

`runArnoldWalk` moves him with the left/right arrows or A/D. Two things in it are worth borrowing:

- **Facing** is `RiggedEntity.setFlipped`, which reflects the whole rig across the character's own
  centre line — he turns on the spot, and no mirrored art is needed.
- **The walk is procedural**, computed from one phase angle rather than keyframes (see `WalkCycle`),
  because clips do not exist yet. Its travel speed is *derived* from the rig's leg length and swing
  angle rather than picked, which is what stops the feet skating; hard-coding a speed and tuning it
  by eye is how characters end up moon-walking.

## The cast: Nori, Bastien, Eric

Three original characters on one shared skeleton (the same 16 bones as Arnold), plus a pose library
and a clip format. Everything is data under `assets/data/character-kit/`:

| file | what it holds |
|---|---|
| `rig-manifest.json` | the contract: pivots, limb lengths, preferred bend side, angle limits, control ranges |
| `characters.json` | per-character build and palette, bind-rig constants, seats, `canvasScale` |
| `poses/<id>.json` | `base` plus 10 named poses (`stand`, `think`, `sit`, `lean`, `walk`, `laugh`, `crouch`, `wave`, `glide`, `jump`) |
| `clips/<id>.json` | clips, e.g. `hop-and-wave` |
| `gestures.json`, `expressions.json` | hands and faces; drawn through slots, exported with `--slots` (see [Exporting slots](#exporting-slots) and [Slots at runtime](#slots-at-runtime)) |
| `golden/resolved-poses.json` | the prototype's own resolved output, used as test fixtures |

An entity opts in with `"characterId": "nori"` next to its `rigId`. An action whose id matches a clip
(`hop-and-wave`) plays that clip when the entity `play`s it; `loop` comes from the action JSON.

Art is exported, not drawn by hand: `node tools/character-kit/export.js` writes each character's 16
parts (I-pose, every limb a straight capsule between its pivots) to `assets-src/characters/<id>/`,
then `tools/build-character.sh <id>` rasterizes them.

### Exporting slots

`--slots` takes the eyes, brows and mouth (and Bastien's mustache) off the head part and exports each as a
set of variant images; the hands get one variant per gesture. The bones keep their parts (the head without
its face, the hands relaxed):

```sh
node tools/character-kit/export.js nori --slots
node tools/character-kit/export.js bastien --slots --body hourglass --outfit business
tools/build-character.sh bastien
```

The source `rig.json` gains `slots`, the variants go to `slots/<slot>_<variant>.svg`, and
`build-character.sh` writes them as trimmed PNGs and lists them in the runtime rig:

```json
"slots": [{ "id": "mouth", "bone": "head", "z": 133,
  "variants": [{ "id": "grin", "part": "sprites/characters/bastien/mouth_grin.png",
                 "trimX": 478.0, "trimY": 400.0, "partWidth": 64.0, "partHeight": 36.0 }] }]
```

| slot | bone | variants |
|---|---|---|
| `eyes` | head | the `eyes` values of `expressions.json` |
| `brows` | head | `neutral` and the `brows` values |
| `mouth` | head | the `mouth` values |
| `mustache` (Bastien) | head | one per mouth value, as the mustache lifts or droops with the mouth |
| `hand_far`, `hand_near` | the hand bones | one per gesture of `gestures.json` |

Variants are drawn looking ahead; the gaze offsets of `expressions.json` are left to the runtime. A slot
draws in front of its bone's part, so when it is active it replaces the hand art (hands) or completes the
head (face). With slots, bone `z` values are ten times their part number and a slot's `z` is its bone's
plus its position on the bone, which keeps the face behind the near arm. Without `--slots` nothing changes.

### Building a character: body type and outfit

The exporter builds a character from a body type and an outfit of `assets/data/character-kit/wardrobe.json`
(13 body types, 7 outfits; the rules are in the [style guide](character-style-guide.md)):

```sh
node tools/character-kit/export.js nori --body hourglass --outfit business
node tools/character-kit/export.js bastien --body own --outfit trunks --out /tmp/bastien-trunks
```

Either flag selects the builder (`own` is the character's own body or clothes). Without flags the
character keeps its own art, unchanged. The parts go to `assets-src/characters/<id>-<body>-<outfit>/`
unless `--out` is given; non-default builds are generated on demand and not committed. Rasterize one with
`tools/build-character.sh <id>-<body>-<outfit>`.

What a body type changes: the torso outline (one smooth curve through the shoulder, chest, waist and hip
widths, softened polygon when `angular`), the pelvis, limb thickness, leg length, and the skeleton: shoulders
at `150 ± (sh/2 − 16)`, hips at `150 ± 0.23·hp`. What an outfit changes: clothing shapes and colours only, and
it never touches the body. Far limbs use the shade palette, as in the style guide.

Two differences from the prototype, both because parts are rigid: limbs are straight capsules (no knee
creases or tube bending), and collars, ties and mock-necks are drawn on the `neck` part, over the neck
column, so the column never covers them. The jacket hem is drawn on the `torso` part.

Checks, with plain `node` and no dependencies:

```sh
node tools/character-kit/selfcheck.js      # exports Nori in all 91 builds; 16 parts, round shapes only, far limbs in shade
node tools/character-kit/palette-check.js  # shade rule and lineup hues; warnings, --strict makes them fail
```

`palette-check.js` currently warns that the skin shades are mixed about 35% toward deep purple (the guide
says 15–25%), that Nori's and Eric's hair shades are not darker, and that Bastien's teal cardigan and Eric's
mint overalls share a hue.

### Poses and clips

A pose lists only what it changes from `base`. Limbs are either angles (`a`, `b`) or an IK target
(`t`); `bend` (1 or -1) is the stored elbow/knee side, so IK never flips a limb. `armL`/`legL` are
the far limbs of a left-facing character. A clip is pose keys with easing plus per-control tracks:

```json
{ "id": "hop-and-wave", "fps": 30, "startFrame": 0, "endFrame": 130,
  "keys": [ { "frame": 0, "pose": "stand" }, { "frame": 16, "pose": "crouch", "ease": "inOut" } ],
  "tracks": { "armR.wrist": [ { "frame": 80, "value": 0 }, { "frame": 88, "value": 26 } ] } }
```

Evaluation is deterministic: any frame, in any order. Numbers blend linearly between keys, shaped by
the arriving key's `ease` (`linear`, `in`, `out`, `inOut` default, `hold`); `hand`, `layer`, `expr`,
`look`, `seat`, `facing` and `bend` switch exactly on a key. Tracks override last. A key may carry
`set`, deep-merged onto the pose.

### Prototype angles to Nofy bone rotations

Counter-clockwise degrees, relative to the parent (`PoseApplier`):

| bone | rotation |
|---|---|
| `pelvis` | `-root.rot` |
| `torso` | `-spine` (Bastien's -5 stoop is added to every pose) |
| `head` | `-neck` (`neck` bone stays 0) |
| `upperarm_*`, `thigh_*` | `+a` |
| `forearm_*`, `shin_*` | `+b` |
| `hand_*` | `-wrist` |
| `foot_*` | `-(0.15 * (a + b) + foot)` |

`root.x/y` and the contact placement (feet own the ground, hips own the seat) become
`RiggedEntity.setRootOffset`, in canvas units, so the scale conversion still happens once.

`RigCheck` validates a resolved pose against the manifest (limits, flipped limbs, unreachable IK
targets, floating or sinking feet, seat contact) and is tested on every pose and clip frame.

Known limits of rigid parts: no knee rounding or creases, no foreshortening, no finger posing, the
shoe cannot flip for a backward knee, and arm/leg layering is fixed by `z`.

## Slots at runtime

A rig file may carry an optional top-level `slots` array. A slot is a set of interchangeable parts
pinned to one bone, of which one is drawn:

```json
"slots": [
  { "id": "mouth", "bone": "head", "z": 11, "variants": [
    { "id": "grin", "part": "parts/mouth_grin.png",
      "trimX": 45, "trimY": 85, "partWidth": 10, "partHeight": 4 } ] }
]
```

A variant is placed exactly like a bone's own part (`trimX/Y`, `partWidth/Height` against the
bone's pivot); `z` is the slot's draw order among the bone parts. Rigs without `slots` draw as
before.

| Slot id | Bone | Variant ids | Chosen by |
|---|---|---|---|
| `eyes`, `brows`, `mouth` | `head` | the names `expressions.json` uses | `setExpression` |
| `mustache` | `head` | mouth names | follows the expression's mouth |
| `hand_near`, `hand_far` | the bone of the same id | gesture names of `gestures.json` | `setGesture` |

`RiggedEntity.setExpressions(expressionSet)` hands over the table and shows `calm`;
`setExpression("surprised")` then selects each face slot's variant from the expression (brows
default to `neutral`). `setGesture("near" | "far", "fist")` swaps a hand; a hand slot hides the
bone's own part (the `relaxed` gesture) while a variant is active, and hands start on `relaxed`.
A missing slot or variant leaves that slot empty, so the base art shows. An unknown expression
name or hand throws. Poses and clips cannot set slots yet, and the sim does not carry an
expression.

## Not here yet

Keyframed animation clips (the plan is to author them in DragonBones and import), per-part sprite
animation such as blinking, appearance parameters such as hair graying with age, part-level triggers,
and atlas packing. Body parts are already their own drawable objects pinned to bones, which is the
seam all of those hang off — see `BodyPart`.
