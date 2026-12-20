#!/usr/bin/env node
// Exports Nori in every body type x outfit and checks the style rules a script can see:
// 16 parts, no sharp corners, far limbs in shade colours, derived shades inside the shade rule.
//
//   node tools/character-kit/selfcheck.js
const assert = require('assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { exportCharacter, catalog, wardrobe } = require('./export.js');
const W = require('./wardrobe.js');
const { mixRatio } = require('./palette-check.js');

const FAR_PARTS = ['upperarm_far', 'forearm_far', 'hand_far', 'thigh_far', 'shin_far', 'foot_far'];
const log = console.log;
console.log = () => {}; // the exporter reports every export
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'character-kit-'));

// Removes what a clip path trims: its definition and the group it applies to.
const unclipped = (svg) => svg.replace(/<clipPath[\s\S]*?<\/clipPath>/g, '').replace(/<g clip-path=[^>]*>[\s\S]*?<\/g>/g, '');

// Rounded primitives only: rects have a radius, strokes are round-capped and round-joined, a path is
// curved, round-joined, or the straight-sided body of a capsule (four points between round caps).
function sharpCorners(svg) {
  const found = [], body = unclipped(svg), circles = (body.match(/<circle/g) || []).length;
  for (const [tag] of body.matchAll(/<(rect|path)\b[^>]*>/g)) {
    if (tag.startsWith('<rect') && !/\brx=/.test(tag)) found.push(tag);
    if (/stroke="/.test(tag)) {
      const joined = (/\bd="([^"]*)"/.exec(tag)?.[1].match(/[LQCZ]/gi) || []).length > 1; // one segment has no join
      if (joined && !/stroke-linejoin="round"/.test(tag)) found.push(tag);
      if (!/stroke-linecap="round"/.test(tag) && !/stroke-linejoin="round"/.test(tag)) found.push(tag); // a stroked outline closes with round joins instead
    }
    if (tag.startsWith('<path') && !/stroke="/.test(tag)) {
      const d = /\bd="([^"]*)"/.exec(tag)[1], straight = !/[QCA]/i.test(d);
      if (straight && !(/^M[^MLZ]*(L[^MLZ]*){3}Z$/.test(d.trim()) && circles >= 2)) found.push(tag);
    }
  }
  return found;
}

const names = Object.keys(wardrobe.bodyTypes).flatMap((body) => Object.keys(wardrobe.outfits).map((outfit) => [body, outfit]));
for (const [body, outfit] of names) {
  const label = `nori ${body} ${outfit}`;
  const { parts, rig } = exportCharacter('nori', { body, outfit, out: path.join(tmp, `${body}-${outfit}`) });
  assert.strictEqual(Object.keys(parts).length, 16, `${label}: 16 parts`);
  assert.strictEqual(Object.keys(rig.bones).length, 16, `${label}: 16 bones`);
  for (const [bone, svg] of Object.entries(parts)) assert.deepStrictEqual(sharpCorners(svg), [], `${label}: sharp corner in ${bone}`);

  const o = wardrobe.outfits[outfit], C = W.dress(catalog.characters.nori.colors, o);
  const bases = [C.skin, C.pants, C.top, o.jacket].filter(Boolean).map((c) => c.toUpperCase());
  const shades = [C.skinS, C.pantsS, C.topS, o.jacket && W.darken(o.jacket, 0.15)].filter(Boolean).map((c) => c.toUpperCase());
  for (const bone of FAR_PARTS) {
    const colours = (parts[bone].match(/#[0-9A-Fa-f]{6}/g) || []).map((c) => c.toUpperCase());
    assert.ok(!colours.some((c) => bases.includes(c) && !shades.includes(c)), `${label}: ${bone} uses a base colour`);
  }
  assert.ok(FAR_PARTS.some((bone) => shades.some((s) => parts[bone].toUpperCase().includes(s))), `${label}: far limbs use no shade`);

  if (o.top) {
    for (const [base, shade] of [['top', 'topS'], ['pants', 'pantsS']]) {
      if (o.top === 'none' || o.top === 'swimsuit') if (base === 'top') continue;
      const t = mixRatio(C[base], C[shade]);
      assert.ok(t >= 0.1 && t <= 0.3, `${label}: ${shade} is mixed ${Math.round(t * 100)}%`);
    }
  }
}
// Slots: every character exports its face layers and one hand per gesture, as round shapes, and the
// head part no longer holds the face.
const gestureCount = Object.keys(JSON.parse(fs.readFileSync(path.join(__dirname, '../../assets/data/character-kit/gestures.json'), 'utf8'))).length;
for (const id of Object.keys(catalog.characters)) {
  for (const opts of [{}, { body: 'hourglass', outfit: 'business' }]) {
    const label = `${id} slots ${opts.body || 'own'}`, out = path.join(tmp, `slots-${id}-${opts.body || 'own'}`);
    const { parts, rig, slotFiles } = exportCharacter(id, { ...opts, slots: true, out });
    const full = exportCharacter(id, { ...opts, out: path.join(tmp, `full-${id}-${opts.body || 'own'}`) }).parts;
    assert.deepStrictEqual(rig.slots.map((s) => s.id), ['eyes', 'brows', 'mouth', ...(id === 'bastien' ? ['mustache'] : []), 'hand_far', 'hand_near'], `${label}: slots`);
    assert.strictEqual(Object.keys(parts).length, 16, `${label}: 16 parts`);
    assert.notStrictEqual(parts.head, full.head, `${label}: head keeps its face`);
    for (const slot of rig.slots) {
      const want = { eyes: 7, brows: 6, mouth: 9, mustache: 9 }[slot.id] || gestureCount;
      assert.strictEqual(slot.variants.length, want, `${label}: ${slot.id} variants`);
      assert.ok(rig.bones[slot.bone], `${label}: ${slot.id} bone`);
      for (const v of slot.variants) {
        assert.ok(fs.existsSync(path.join(out, 'slots', v.part + '.svg')), `${label}: ${v.part} written`);
        assert.deepStrictEqual(sharpCorners(slotFiles[v.part]), [], `${label}: sharp corner in ${v.part}`);
      }
      const distinct = new Set(slot.variants.map((v) => slotFiles[v.part])).size;
      assert.ok(distinct >= { eyes: 3, brows: 6, mouth: 3, mustache: 5 }[slot.id] || distinct === gestureCount, `${label}: ${slot.id} variants look alike`);
    }
  }
}

fs.rmSync(tmp, { recursive: true });
console.log = log;
console.log(`ok: ${names.length} builds of nori, slots of 3 characters`);
