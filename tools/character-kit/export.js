#!/usr/bin/env node
// Exports Nori, Bastien and Eric as 16 rigid parts each, in an I-pose bind pose (every limb
// straight down), into assets-src/characters/<id>/{rig.json,parts/NN_<bone>.svg}.
// Then run tools/build-character.sh <id> to rasterize.
//
//   node tools/character-kit/export.js [id...] [--body <bodyType>] [--outfit <outfit>] [--out <dir>] [--slots]
//
// Without --body/--outfit a character keeps its own build and clothes. With either, the character
// is built from wardrobe.json (body type, outfit; see wardrobe.js) into
// assets-src/characters/<id>-<body>-<outfit>/ unless --out says otherwise.
//
// --slots takes the eyes, brows, mouth (and Bastien's mustache) off the head and the gestures off the
// hands: each becomes a slot of variant images, listed under "slots" in rig.json and written to
// slots/<slot>_<variant>.svg. The hand bones keep their relaxed hand as the base part.
//
// Geometry comes from kit.js (the prototype's own drawing code). Each limb segment is a straight
// capsule from its pivot to its child's pivot, so parent and child overlap fully at any angle.
const fs = require('fs');
const path = require('path');
const makeKit = require('./kit.js');
const W = require('./wardrobe.js');

const ROOT = path.resolve(__dirname, '../..');
const DATA = path.join(ROOT, 'assets/data/character-kit');
const read = (f) => JSON.parse(fs.readFileSync(path.join(DATA, f), 'utf8'));
const catalog = read('characters.json');
const gestures = read('gestures.json');
const exprs = read('expressions.json');
const wardrobe = read('wardrobe.json');

// Body frame (300 wide, y down) to the 1024 canvas: X = 512 + (x - 150) * s, ground at GROUND_Y.
// Runtime pose offsets use the same factor (canvasScale in characters.json).
const S = catalog.canvasScale;
const GROUND_Y = 940;
const SOLE_TO_ANKLE = 36; // the shoe turns about the bottom of the sock, 36 below the leg end

// bone, parent, draw order (z = file number, same as Arnold)
const BONES = [
  ['foot_far', 'shin_far'], ['shin_far', 'thigh_far'], ['thigh_far', 'pelvis'], ['pelvis', null],
  ['foot_near', 'shin_near'], ['shin_near', 'thigh_near'], ['thigh_near', 'pelvis'],
  ['upperarm_far', 'torso'], ['forearm_far', 'upperarm_far'], ['hand_far', 'forearm_far'],
  ['torso', 'pelvis'], ['neck', 'torso'], ['head', 'neck'],
  ['upperarm_near', 'torso'], ['forearm_near', 'upperarm_near'], ['hand_near', 'forearm_near'],
];

// Variant ids of each face slot, in the order expressions.json first uses them.
function faceVariants() {
  const v = { eyes: [], brows: ['neutral'], mouth: [] };
  for (const e of Object.values(exprs.expressions)) for (const k of Object.keys(v)) if (e[k] && !v[k].includes(e[k])) v[k].push(e[k]);
  return v;
}

// The slot sprites of one character: the face layers of its head and one hand per gesture.
// hands: { far: { at: wrist point, skin }, near: ... }. The mustache has one variant per mouth, as it follows the mouth.
function slotSvgs(id, k, wrap, headT, COL, hands) {
  const fv = faceVariants(), slots = [], files = {};
  const add = (slot, bone, ids, draw) => {
    slots.push({ id: slot, bone, variants: ids.map((v) => ({ id: v, part: `${slot}_${v}` })) });
    for (const v of ids) files[`${slot}_${v}`] = wrap(draw(v));
  };
  const face = (slot, e) => `<g transform="${headT}">${k.headSVG({ look: 'ahead', slot, e }, 'front')}</g>`;
  add('eyes', 'head', fv.eyes, (v) => face('eyes', { eyes: v }));
  add('brows', 'head', fv.brows, (v) => face('brows', { brows: v }));
  add('mouth', 'head', fv.mouth, (v) => face('mouth', { mouth: v }));
  if (id === 'bastien') add('mustache', 'head', fv.mouth, (v) => face('mustache', { mouth: v }));
  for (const side of ['far', 'near']) {
    const h = hands[side];
    add('hand_' + side, 'hand_' + side, Object.keys(gestures), (g) =>
      `<g transform="translate(${W.f(h.at)})">${k.handSVG(g, 0, null).replaceAll(COL.skin, h.skin)}</g>`);
  }
  return { slots, files };
}

// Either flag selects the wardrobe builder, even when it names "own".
function exportCharacter(id, { body, outfit, out, slots } = {}) {
  if (body !== undefined || outfit !== undefined) return exportVariant(id, body || 'own', outfit || 'own', out, slots);
  const ch = catalog.characters[id];
  const b = ch.build;
  const COL = ch.colors;
  const k = makeKit(id, COL, gestures, exprs.expressions, exprs.lookOffsets);
  const { f, ln, tube, handSVG, crotch, torsoSVG, headSVG } = k;
  const [H0, N] = [catalog.h0, catalog.n];
  const y0 = 19 + (catalog.adultLengths.leg[0] + catalog.adultLengths.leg[1]) - (b.leg[0] + b.leg[1]);
  const a = S * b.scale;
  const tx = 512 - 150 * a;
  const ty = GROUND_Y + S * (y0 - 598) * b.scale;
  const pt = (p) => [tx + a * p[0], ty + a * p[1]];
  const wrap = (inner) =>
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">` +
    `<g transform="matrix(${a} 0 0 ${a} ${tx} ${ty})">${inner}</g></svg>\n`;

  // straight limbs: S, elbow/knee, wrist/ankle
  const limbs = {};
  for (const key of ['armL', 'armR', 'legL', 'legR']) {
    const r = catalog.bindRig[key];
    const [l1, l2] = key.startsWith('arm') ? b.arm : b.leg;
    const s = r.S;
    limbs[key] = { r, S: s, E: [s[0], s[1] + l1], H: [s[0], s[1] + l1 + l2] };
  }

  // capsule between two points on a vertical line, with its own radius at each end
  const cap = (x, y0_, r0, y1, r1, fill, bottomCap = true) =>
    `<circle cx="${x}" cy="${y0_}" r="${r0}" fill="${fill}"/>` +
    (bottomCap ? `<circle cx="${x}" cy="${y1}" r="${r1}" fill="${fill}"/>` : '') +
    `<path d="M${x - r0} ${y0_} L${x + r0} ${y0_} L${x + r1} ${y1} L${x - r1} ${y1}Z" fill="${fill}"/>`;

  const svg = {};

  for (const [side, key] of [['far', 'legL'], ['near', 'legR']]) {
    const L = limbs[key];
    const w = L.r.w;
    const T = [L.S[0], L.S[1] - 12];
    svg['thigh_' + side] = cap(L.S[0], T[1], w[0] - 0.5, L.E[1], w[1], COL.pants);
    const A = [L.H[0], L.H[1] - 8];
    svg['shin_' + side] =
      `<g transform="translate(${f(L.H)})"><rect x="-11" y="-4" width="22" height="40" fill="${COL.sock}"/>` +
      `<rect x="-25" y="-18" width="50" height="20" rx="6" fill="${COL.cuff}"/></g>` +
      cap(L.E[0], L.E[1], w[1], A[1], w[2], COL.pants, false) +
      `<circle cx="${L.E[0]}" cy="${L.E[1]}" r="${w[1]}" fill="${COL.pants}"/>`;
    svg['foot_' + side] =
      `<g transform="translate(${f(L.H)})"><path d="M15 52 L-30 52 Q-34 52 -34 48 Q-34 34 -19 33 L8 33 Q15 33 15 41Z" fill="${COL.shoe}"/></g>`;
  }

  svg.pelvis =
    crotch(limbs.legL, limbs.legR) +
    `<circle cx="${H0[0]}" cy="${H0[1] + 16}" r="24" fill="${COL.pants}"/>` +
    `<path d="M101 318 L199 318 Q206 340 199 354 Q190 366 168 368 L132 368 Q110 366 101 354 Q94 340 101 318Z" fill="${COL.pants}"/>` +
    `<path d="M108 330 L132 343 M192 330 L168 343" ${ln(3.5, COL.cuff)}/>`;

  svg.torso = torsoSVG();
  svg.neck = `<path d="M150 208 L150 182" ${ln(30, COL.skinS)}/>`;
  const hdy = b.headDy || 0;
  const headT = `translate(${N[0]} ${N[1] + hdy}) scale(${b.head}) translate(${-N[0]} ${-N[1]})`;
  const face = { look: 'ahead', expr: 'calm' };
  svg.head = `<g transform="${headT}">${headSVG(face, 'back')}${headSVG(slots ? { ...face, slot: 'base' } : face, 'front')}</g>`;

  const hands = {};
  for (const [side, key] of [['far', 'armL'], ['near', 'armR']]) {
    const L = limbs[key];
    const far = side === 'far';
    const skin = far ? COL.skinS : COL.skin;
    const cloth = far ? COL.topS : COL.top;
    const x = L.S[0];
    let upper = cap(x, L.S[1], 13, L.E[1], 13, skin);
    let fore = cap(x, L.E[1], 13, L.H[1], 13, skin);
    if (ch.longSleeves) {
      const wy = L.E[1] + (L.H[1] - L.E[1]) * 0.82;
      upper += cap(x, L.S[1], 16.5, L.E[1], 16.5, cloth);
      fore += cap(x, L.E[1], 16.5, wy, 16.5, cloth);
      fore += `<path d="M${x} ${wy - (L.H[1] - L.E[1]) * 0.06} L${x} ${wy}" ${ln(35, COL.hem)}/>`;
    } else {
      const cy = L.S[1] + (L.E[1] - L.S[1]) * 0.5;
      upper += `<path d="M${x} ${L.S[1]} L${x} ${cy}" ${ln(36, cloth)}/>`;
    }
    svg['upperarm_' + side] = upper;
    svg['forearm_' + side] = fore;
    svg['hand_' + side] =
      `<g transform="translate(${f(L.H)})">${handSVG('relaxed', 0, null).replaceAll(COL.skin, skin)}</g>`;
    hands[side] = { at: L.H, skin };
  }

  // pivots, canvas space
  const P = {
    pelvis: H0, torso: H0, neck: N, head: N,
  };
  for (const side of ['far', 'near']) {
    const A = limbs[side === 'far' ? 'armL' : 'armR'];
    const Lg = limbs[side === 'far' ? 'legL' : 'legR'];
    P['upperarm_' + side] = A.S; P['forearm_' + side] = A.E; P['hand_' + side] = A.H;
    P['thigh_' + side] = Lg.S; P['shin_' + side] = Lg.E;
    P['foot_' + side] = [Lg.H[0], Lg.H[1] + SOLE_TO_ANKLE];
  }

  const sl = slots && slotSvgs(id, k, wrap, headT, COL, hands);
  return writeParts(id, ch.name, path.join(ROOT, 'assets-src/characters', id), svg, P, pt, wrap, out, sl);
}

// Writes the 16 part SVGs and rig.json; returns the part svgs and the rig for tests.
function writeParts(id, name, outDefault, svg, P, pt, wrap, out, sl) {
  const outDir = out || outDefault;
  fs.mkdirSync(path.join(outDir, 'parts'), { recursive: true });
  const rig = { canvas: [1024, 1024], png_scale: 2, note: `${name}: I-pose bind pose, exported by tools/character-kit/export.js.`, bones: {} };
  const parts = {};
  BONES.forEach(([bone, parent], i) => {
    const part = String(i + 1).padStart(2, '0') + '_' + bone;
    parts[bone] = wrap(svg[bone]);
    fs.writeFileSync(path.join(outDir, 'parts', part + '.svg'), parts[bone]);
    rig.bones[bone] = { pivot: pt(P[bone]).map((v) => Math.round(v * 10) / 10), parent, part };
  });
  fs.rmSync(path.join(outDir, 'slots'), { recursive: true, force: true });
  if (sl) {
    fs.mkdirSync(path.join(outDir, 'slots'), { recursive: true });
    for (const [part, svgText] of Object.entries(sl.files)) fs.writeFileSync(path.join(outDir, 'slots', part + '.svg'), svgText);
    rig.slots = sl.slots;
  }
  fs.writeFileSync(path.join(outDir, 'rig.json'), JSON.stringify(rig, null, 2) + '\n');
  console.log('exported', path.relative(ROOT, outDir));
  return { parts, rig, slotFiles: sl && sl.files };
}

// A character built from a body type and an outfit of wardrobe.json. Limbs are straight capsules
// as above; the far limbs use the shade palette, and collars live on the neck part so the neck
// column never covers them.
function exportVariant(id, bodyId, outfitId, out, slots) {
  const ch = catalog.characters[id], b = ch.build;
  const bodyType = wardrobe.bodyTypes[bodyId], o = wardrobe.outfits[outfitId];
  if (!bodyType) throw new Error(`unknown body type "${bodyId}": ${Object.keys(wardrobe.bodyTypes).join(', ')}`);
  if (!o) throw new Error(`unknown outfit "${outfitId}": ${Object.keys(wardrobe.outfits).join(', ')}`);
  const body = { arm: 1, leg: 1, legLen: 1, angular: false, bust: 0, waistY: 296, thigh: 1, ...wardrobe.characterBodies[id], ...bodyType };
  const COL = W.dress(ch.colors, o), FAR = W.farPalette(COL, o);
  const { f, ln } = W;
  const k = makeKit(id, COL, gestures, exprs.expressions, exprs.lookOffsets);
  const [H0, N] = [catalog.h0, catalog.n];
  const rig = W.rigFor(body, b, catalog.adultLengths.leg);
  const a = S * b.scale, tx = 512 - 150 * a, ty = GROUND_Y + S * (rig.y0 - 598) * b.scale;
  const pt = (p) => [tx + a * p[0], ty + a * p[1]];
  const { defs } = W.printer(o);
  const wrap = (inner) =>
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">` +
    `<g transform="matrix(${a} 0 0 ${a} ${tx} ${ty})">${inner.includes('url(#print)') ? defs : ''}${inner}</g></svg>\n`;

  const limbs = {};
  for (const key of ['armL', 'armR', 'legL', 'legR']) {
    const r = rig[key];
    limbs[key] = { r, S: r.S, E: [r.S[0], r.S[1] + r.L1], H: [r.S[0], r.S[1] + r.L1 + r.L2] };
  }
  const cap = (x, y0_, r0, y1, r1, fill, bottomCap = true) =>
    `<circle cx="${x}" cy="${y0_}" r="${r0}" fill="${fill}"/>` +
    (bottomCap ? `<circle cx="${x}" cy="${y1}" r="${r1}" fill="${fill}"/>` : '') +
    `<path d="M${x - r0} ${y0_} L${x + r0} ${y0_} L${x + r1} ${y1} L${x - r1} ${y1}Z" fill="${fill}"/>`;

  const svg = {};
  const lw = o.legwear || 'pants';
  for (const [side, key] of [['far', 'legL'], ['near', 'legR']]) {
    const L = limbs[key], w = L.r.w, P = side === 'far' ? FAR : COL;
    const legC = lw === 'pants' ? P.pants : P.skin;
    const T = [L.S[0], L.S[1] - 12 + Math.max(0, w[0] - 24)];
    let thigh = cap(L.S[0], T[1], w[0] - 0.5, L.E[1], w[1], legC);
    if (lw === 'shorts') {
      // loose board shorts: a wider capsule over the thigh, ending just above the knee, with a hem band
      const endY = T[1] + (L.E[1] - T[1]) * 1.02, ws = w[0] + 5;
      thigh += cap(L.S[0], T[1], ws, endY, ws - 1, P.pants) + cap(L.S[0], T[1], ws, endY, ws - 1, 'url(#print)') +
        `<path d="M${L.S[0] - ws + 1} ${endY - 6} L${L.S[0] + ws - 1} ${endY - 6}" ${ln(5, W.darken(P.pants, 0.2))}/>`;
    }
    svg['thigh_' + side] = thigh;
    const A = [L.H[0], L.H[1] - 8];
    svg['shin_' + side] =
      `<g transform="translate(${f(L.H)})"><rect x="-11" y="-4" width="22" height="40" rx="6" fill="${P.sock}"/>` +
      (lw === 'pants' ? `<rect x="${-25 * body.leg}" y="-18" width="${50 * body.leg}" height="20" rx="6" fill="${W.darken(P.pants, 0.1)}"/>` : '') + '</g>' +
      cap(L.E[0], L.E[1], w[1], A[1], w[2], legC, lw !== 'pants') +
      `<circle cx="${L.E[0]}" cy="${L.E[1]}" r="${w[1]}" fill="${legC}"/>`;
    svg['foot_' + side] = `<g transform="translate(${f(L.H)})">${W.shoeSVG(o.shoe, COL.shoe, P.sock)}</g>`;
  }

  svg.pelvis = W.crotch(rig, lw === 'none' ? COL.skin : COL.pants) + W.pelvisSVG(body, o, COL);
  const torso = W.torsoParts(id, body, o, COL);
  svg.torso = torso.torso;
  svg.neck = `<path d="M150 208 L150 182" ${ln(30, COL.skinS)}/>` + torso.collar;
  const headT = `translate(${N[0]} ${N[1] + (b.headDy || 0)}) scale(${b.head}) translate(${-N[0]} ${-N[1]})`;
  const face = { look: 'ahead', expr: 'calm' };
  svg.head = `<g transform="${headT}">${k.headSVG(face, 'back')}${k.headSVG(slots ? { ...face, slot: 'base' } : face, 'front')}</g>`;

  const long = o.top ? o.sleeves === 'long' : ch.longSleeves;
  const hands = {};
  for (const [side, key] of [['far', 'armL'], ['near', 'armR']]) {
    const L = limbs[key], far = side === 'far', P = far ? FAR : COL, r = L.r.r, x = L.S[0];
    const sleeve = o.jacket ? (far ? W.darken(o.jacket, 0.15) : o.jacket) : P.top;
    const cuff = o.jacket ? (far ? W.darken(o.shirt, 0.12) : o.shirt) : COL.hem;
    const at = (t) => L.E[1] + (L.H[1] - L.E[1]) * t;
    let upper = cap(x, L.S[1], r, L.E[1], r, P.skin), fore = cap(x, L.E[1], r, L.H[1], r, P.skin);
    if (o.top && o.sleeves === 'none') upper += `<circle cx="${x}" cy="${L.S[1]}" r="${14.5 * body.arm}" fill="${P.skin}"/>`;
    if (long) {
      const rs = 16.5 * body.arm, wy = at(o.jacket ? 0.74 : 0.82);
      if (o.jacket) fore += `<path d="M${x} ${at(0.66)} L${x} ${at(0.8)}" ${ln(25 * body.arm, cuff)}/>`;
      upper += cap(x, L.S[1], rs, L.E[1], rs, sleeve);
      fore += cap(x, L.E[1], rs, wy, rs, sleeve);
      if (!o.jacket) fore += `<path d="M${x} ${at(0.76)} L${x} ${wy}" ${ln(35 * body.arm, cuff)}/>`;
    } else if (!(o.top && o.sleeves === 'none')) {
      upper += `<path d="M${x} ${L.S[1]} L${x} ${L.S[1] + (L.E[1] - L.S[1]) * 0.5}" ${ln(36 * body.arm, sleeve)}/>`;
    }
    svg['upperarm_' + side] = upper;
    svg['forearm_' + side] = fore;
    svg['hand_' + side] = `<g transform="translate(${f(L.H)})">${k.handSVG('relaxed', 0, null).replaceAll(COL.skin, P.skin)}</g>`;
    hands[side] = { at: L.H, skin: P.skin };
  }

  const P = { pelvis: H0, torso: H0, neck: N, head: N };
  for (const side of ['far', 'near']) {
    const A = limbs[side === 'far' ? 'armL' : 'armR'], Lg = limbs[side === 'far' ? 'legL' : 'legR'];
    P['upperarm_' + side] = A.S; P['forearm_' + side] = A.E; P['hand_' + side] = A.H;
    P['thigh_' + side] = Lg.S; P['shin_' + side] = Lg.E;
    P['foot_' + side] = [Lg.H[0], Lg.H[1] + SOLE_TO_ANKLE];
  }
  const name = `${ch.name}, ${bodyId} body, ${outfitId} outfit`;
  const sl = slots && slotSvgs(id, k, wrap, headT, COL, hands);
  return writeParts(id, name, path.join(ROOT, 'assets-src/characters', `${id}-${bodyId}-${outfitId}`), svg, P, pt, wrap, out, sl);
}

module.exports = { exportCharacter, catalog, wardrobe };

if (require.main === module) {
  const args = process.argv.slice(2), opts = {}, ids = [];
  for (let i = 0; i < args.length; i++) {
    if (args[i] === '--slots') opts.slots = true;
    else if (args[i].startsWith('--')) opts[args[i].slice(2)] = args[++i];
    else ids.push(args[i]);
  }
  (ids.length ? ids : Object.keys(catalog.characters)).forEach((id) => exportCharacter(id, opts));
}
