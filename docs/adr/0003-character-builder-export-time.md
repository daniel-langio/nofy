# 0003. A character is built at export time from body type, outfit and palette

Date: 2026-12-20. Status: Accepted.

## Context

`docs/character-style-guide.md` defines one skeleton with many bodies (13 body types), 7 outfits, per-character palettes with one shade per colour, and a checklist (silhouette, joints, palette lineup). The engine draws rigid parts: a body type moves pivots and changes part art.

## Decision

- A build is the triple of body type, outfit and palette, plus the character's proportions. `tools/character-kit` turns it into the 16 part SVGs and `rig.json`; `tools/build-character.sh` rasterises them. Outputs are committed.
- Body types, outfits and palettes are data (`assets/data/character-kit/wardrobe.json`, `characters.json`), not code.
- The style guide's rules are checked by the tool: a shade is the base mixed 15-25% toward `#2A0E5A`, far limbs use the shade, characters of one lineup do not share a main clothing hue, every part passes the rig check.
- Clothing becomes its own slot layer so outfits can change at runtime.

## Consequences

- One rig per character and body; changing a body type means exporting again.
- A new character is data plus an export, and fails the build if it breaks a style rule.
