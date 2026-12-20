# Nofy character style guide

How Nofy's characters look, how they are built, and the rules that keep every new character, outfit and pose consistent. Every picture is rendered from the working prototype (`reference/pose-studio.html` in the handoff), so what you see here is exactly what the rig draws.

Read this before drawing a new character, adding clothing, or exporting parts to the engine. When a rule and a picture disagree, the picture is the target and the rule needs fixing.

---

## 1. The look in one paragraph

Flat, friendly, rounded vector characters in the tradition of explainer animation. Big heads, chunky limbs, big round hands. Solid colour fills with no outlines, and one darker tone for depth. Every shape is soft-cornered, and every part flows into the next without a visible seam. Skin is a stylised purple set by the scene's palette, not a realistic skin tone. Characters read first by silhouette, then by colour, and only then by detail.

![The cast: Nori, Bastien and Eric](images/style-guide/01-cast-lineup.png)

---

## 2. The five core rules

These came out of many rounds of art direction. Treat them as requirements.

1. **Round and seamlessly joined.** No sharp corners on any shape: hair, collars, mustaches, hats, sleeves. Parts melt into each other at joints, with no gaps, notches, shelves or spikes at the neck, shoulders, hips, crotch or ankles. But don't over-inflate: a seat that was too round "looked like a diaper".
2. **Flat colour, no outlines.** Each part is one fill. Depth comes from a single darker shade tone, never from gradients or line work. The far arm and far leg are one shade darker, so overlapping limbs stay readable.
3. **Chunky proportions.** Big head; thick limbs that run straight into big round hands; the hand is wider than the forearm, with no wrist narrowing.
4. **Physical coherence.** Feet rest on the ground or the seat. Shoes point the way the knee points. Socks and cuffs stay locked to the shin, and only the shoe tilts at the ankle. The head stays centred on the neck.
5. **Readability first.** Every limb reads on its own, and different characters are distinguishable by silhouette alone.

---

## 3. Silhouette and lineup

Fill each character in one dark colour: you should still know who it is. Then put the whole cast side by side: no two characters may blur together in outline, size or colour.

![Silhouette test](images/style-guide/02-silhouette-test.png)

What makes each silhouette distinct:

| Character | Height | Head | Distinguishing outline |
|---|---|---|---|
| Nori | 1.0 (reference) | 1.0 | Square bob haircut, straight posture, slim legs |
| Bastien | 0.9 × Nori | 1.06 | Bald round head with side tufts, round belly, gentle forward stoop (−5°), shorter legs |
| Eric | 0.63 × Nori | 1.62 (lowered) | Huge round head with curls, about 3 heads tall, short limbs |

The first silhouette test failed: Bastien had Nori's body and only his head differed. He got his own build (belly, stoop, shorter legs) to pass. **Any new character must pass this test before detailing starts.**

---

## 4. Shape language

Circles and soft rounded rectangles say *friendly, safe, warm*, and that is the whole cast's personality. Use them everywhere.

- **Heads:** rounded rectangles with a corner radius of about a third of the width (Nori, Bastien), or a near-circle for a child (Eric). Ears are circles on both sides.
- **Hair:** large simple masses (Nori's bob), or clusters of overlapping circles (Eric's curls). Never spiky strands.
- **Torso:** one smooth outline through shoulder, chest, waist and hip widths (see section 8). Angular body types are allowed, but their corners are softened by a round stroke.
- **Limbs:** thick tubes with round ends. Knees and elbows bend as smooth curves, never as hinges.
- **Details:** buttons, glasses and badges are circles; pockets and seams are short round-capped strokes.

The only straight lines are small interior marks: seams, pocket slits, ribs on a sweater hem.

![Heads](images/style-guide/03-heads.png)

### Faces

- Eyes are solid dots (a small white highlight only on children).
- Brows are thick round-ended strokes in the hair colour, sitting above glasses, never behind them.
- The nose is one short curved stroke in the skin shade.
- Cheeks are soft ovals in the cheek colour.
- The mouth is a single shape: a curve for calm, a filled shape with a tongue for laughing.
- **Bastien's mustache covers his mouth, so his mood comes from his brows and the mustache itself, which lifts when he smiles and droops when he frowns.**

---

## 5. Expressions

Twelve expressions, each made only of eye, brow and mouth shapes. Gaze (where the eyes look) is set separately.

![Bastien's expressions](images/style-guide/04-expressions-bastien.png)

![Nori's expressions](images/style-guide/05-expressions-nori.png)

Rules:
- Change as few parts as possible: most expressions change two of the three (eyes, brows, mouth).
- Keep the mouth smaller than half the face width except for *laugh* and *surprised*.
- Closed or squeezed eyes are curved strokes, not lines.

---

## 6. Hands

Hands carry a lot of expression in this style, through their outline rather than detail.

- A **soft mitten**: a slightly tall round palm, wider than the forearm.
- **Four thick fingers** whose bases are hidden inside the palm, so only their rounded tips show as a scalloped edge.
- A **short, thick thumb** that grows out of the side of the palm and is drawn behind it. It's never a thin stick. A thumbs-up is the one case where it's drawn in front.
- One flat colour, no outline, no wrist: the arm runs straight into the hand.
- Gestures (open, fist, point, peace, thumbs up, claw, pinch, wave) are parameters: finger spread, a curl per finger, thumb angle and thumb curl.
- Held props (cup, bag) stay upright whatever the arm does.

![Hands](images/style-guide/15-hands.png)

---

## 7. Colour

### Palettes

Each character has a small palette: one or two clothing colours, one accent, plus a skin tone and its shade. Exact values:

![Palettes](images/style-guide/16-palettes.png)

### Rules

- **Skin is scene-graded:** the cast uses a stylised purple family (`#B246C4` to `#C454D6`), chosen by the scene palette. Skin is never drawn in realistic tones in this style.
- **One shade per colour:** each fill has exactly one darker partner (for example top / top shade). The shade is the base mixed about 15–25% toward deep purple `#2A0E5A`, never toward black or grey, so shadows stay warm.
- **Far limbs use the shade:** the far arm, far sleeve and far leg are always the shade colour.
- **Accent** (buttons, necklace, badges) is the warm yellow `#FFD93B`, shared by the whole cast.
- **Lineup check:** characters standing together must not share a main clothing hue. An open issue: Bastien's teal cardigan and Eric's mint overalls are close; change one of them.
- **Prints** (swimwear) are a tile of soft shapes in a lighter tint of the garment colour, never a contrasting colour.

---

## 8. Construction: one skeleton, many bodies

Every character uses the same skeleton: hips → spine → neck → head, two arms (shoulder → elbow → wrist → hand), two legs (hip → knee → ankle → foot). Limbs are drawn as soft tubes over these bones.

![Skeleton](images/style-guide/17-skeleton.png)

Per character you set: overall scale, head scale, arm lengths and leg lengths. Per body type you set shoulder, chest, waist and hip widths, bust, waist height, limb and thigh thickness, and whether the outline is round or angular. The skeleton follows the body: shoulders move with the shoulder width, and hips with the hip width.

### Body types

Female types follow a cartoon torso chart from narrowest to fullest. In each picture, the top row is the drawn body and the bottom row is its silhouette.

![Female body types](images/style-guide/08-body-types-female.png)

![General body types](images/style-guide/09-body-types-general.png)

Rules:
- The torso hem, the pelvis and the jacket hem all follow **one hip curve**, widest low at the hip line. No part of the outline steps out on its own.
- Thighs may fill the hips but never stick out past them.
- On wide hips or a narrow waist, hanging arms angle out just enough to clear the hip line, so the body shape stays visible between the arms.
- A bust is carried by the outline only (a soft chest curve). Interior lines under the bust read as a seam in this style, so they aren't used.

---

## 9. Joints: where this style usually breaks

Almost every fix during development was at a junction or a corner, not in a main shape. Check these first on any new character, outfit or pose.

![Hips and knees](images/style-guide/12-joints-hips-knees.png)

- **Crotch:** a curved fabric fillet joins the inner edges of the two thighs, so a lifted leg never opens a notch at the seat.
- **Seat:** flat underneath with rounded corners only. Too round looks like a diaper.
- **Knees:** the knee rounds off as it bends; the outside stretches, the inside squashes, and two soft creases fade in on the inside.
- **Untucked tops** (tee, cardigan, polo, sweater, overalls) hang **over** the trousers' waist. Tucked shirts go into the trousers.
- **Jacket hem:** traces the torso's actual outline, then follows the hips, so the jacket reads as one piece.

![Shoulders and arms](images/style-guide/13-joints-shoulders-arms.png)

- **Bare shoulders** grow out of a soft round shoulder in the torso's skin tone; the arm is never a tube stuck onto the torso.
- **The far arm** starts a little way down the upper arm, so its round end never peeks above the shoulder line.
- **Short sleeves** are a rounded cap over the upper arm. **Long sleeves** end in a band. Under a jacket, the shirt cuff is a slim band no wider than the sleeve, otherwise it forms a halo around the wrist.
- **The neck** is a column that runs up into the head, so the head stays centred on it at any tilt.

![Feet](images/style-guide/14-feet.png)

- Shoes point the way the knee points. A knee bent backward means a twisted leg, so the shoe flips.
- Sock and cuff stay in line with the shin; only the shoe turns, at the ankle.
- All footwear (oxford, loafer, sneaker, chelsea boot, flip-flop, bare foot) shares one footprint, so styles swap freely.

---

## 10. Clothing

Outfits replace clothing shapes and colours, never the body. They combine freely with every character and body type.

![Outfits](images/style-guide/10-outfits.png)

![Outfits on different bodies](images/style-guide/11-outfit-on-bodies.png)

Rules:
- A garment is one fill plus its shade. Details (lapels, plackets, buttons, drawstrings, ribbed hems) are simple shapes in the shade or the accent colour.
- Clothes follow the body outline exactly. They are drawn by clipping to the torso shape, so they can never bulge out of it.
- Under a jacket, the body is filled with the jacket colour, and the shirt only shows in the neckline. Otherwise a hairline of shirt colour appears at the jacket's edge.
- Keep accessories soft and simple. A hard-edged accessory, or one that hides the head's outline (like a hat), usually hurts the character more than it helps.

---

## 11. Poses

One pose library serves every character. Poses can be written as joint angles or as targets ("hand at the chin"), and targets scale to each character's reach.

![Pose library](images/style-guide/06-pose-library.png)

![The same poses on every character](images/style-guide/07-same-pose-every-body.png)

Rules:
- Feet own the ground, hips own the seat: the rig places a standing character so its lowest shoe touches the ground, and a seated one so its hips rest on the seat.
- Elbows and knees always bend the stored way, so they never flip mid-animation.
- A character's built-in traits are applied to every pose (Bastien's stoop never disappears, even when he jumps).
- Every pose must pass the automatic rig check: joint limits, no flips, feet on the ground, hips on the seat.

---

## 12. Designing a new character

1. **Write a brief:** who they are, their age, their role in the story, one flaw. Every design choice should trace back to it. For example, Bastien's round glasses make him look curious, and his soft cardigan says warmth and routine.
2. **Pick the build and body type,** then run the silhouette test against the existing cast. If the new character blurs with someone, change proportions before adding detail.
3. **Choose a palette:** skin from the scene family, one or two clothing colours that differ from the cast's, and the shared accent.
4. **Draw the head** with the shape language above, then the clothes, then check every joint from section 9 in at least: standing, sitting, a raised leg, arms crossed, and jumping.
5. **Test personality:** 6 or more expressions and 3 poses that fit the brief.
6. **Document it:** a model sheet with the brief, silhouette and lineup, a turnaround, expressions, poses, palette values, construction notes and do/don't rules. `reference/bastien-model-sheet.html` is the template.

### Originality

Every character must be an original design. Don't trace or rebuild characters, artwork or brand mascots from existing shows, games or companies, even as a starting point. Study references for technique (how hands are simplified, how shapes join), never for a specific design.

---

## 13. Quick checklist

Before a character, outfit or pose is done:

- [ ] Recognisable in silhouette, and distinct from the rest of the cast
- [ ] No sharp corners anywhere; no outlines; no gradients
- [ ] Every fill has exactly one shade partner; far limbs use the shade
- [ ] Neck, shoulders, hips, crotch, knees and ankles show no gap, notch, shelf or spike
- [ ] Hands: round palm wider than the forearm, thumb behind the palm
- [ ] Shoes follow the knee; socks stay on the shin
- [ ] Untucked tops hang over the trousers; jacket hems trace the body
- [ ] Feet on the ground or hips on the seat
- [ ] Passes the rig check in every library pose
