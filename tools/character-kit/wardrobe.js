// Body types and outfits for the character exporter, ported from the prototype
// (reference/pose-studio.html: torsoOutline, widthAt, outfitClothes, jacketHem, pelvisSVG,
// shoeSVG, applyLook). Everything is drawn in the 300-wide body frame, y down, hips at (150, 330).
//
// The prototype draws limbs as bending tubes. The engine draws rigid parts, so here every limb
// segment is a straight capsule between its pivots; knee creases and tube bending are not ported.
const f = (p) => p[0].toFixed(1) + ' ' + p[1].toFixed(1);
const ln = (w, c) =>
  `fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"`;

const SHADE_TARGET = '#2A0E5A';
const hexRGB = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));
const mixHex = (a, b, t) => {
  const [A, B] = [hexRGB(a), hexRGB(b)];
  return '#' + A.map((v, i) => Math.round(v + (B[i] - v) * t).toString(16).padStart(2, '0')).join('');
};
const darken = (c, t = 0.18) => mixHex(c, SHADE_TARGET, t);
const lighten = (c, t = 0.2) => mixHex(c, '#FFFFFF', t);

const HIP_Y = 352;

// Body width between the waist and the widest hip line, eased so the curve leaves the waist gently.
function widthAt(b, y) {
  const t = Math.max(0, Math.min(1, (y - b.waistY) / (HIP_Y - b.waistY)));
  return b.wa + (b.hp - b.wa) * Math.sin((t * Math.PI) / 2);
}

// Closed Catmull-Rom curve through P, as an SVG path plus sampled points (for measuring widths).
function smoothClosed(P) {
  let d = `M${f(P[0])}`;
  const n = P.length;
  const pts = [];
  for (let i = 0; i < n; i++) {
    const [p0, p1, p2, p3] = [P[(i - 1 + n) % n], P[i], P[(i + 1) % n], P[(i + 2) % n]];
    const c1 = [p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6];
    const c2 = [p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6];
    d += ` C${f(c1)} ${f(c2)} ${f(p2)}`;
    for (let s = 0; s < 20; s++) {
      const t = s / 20, u = 1 - t;
      pts.push([0, 1].map((k) => u * u * u * p1[k] + 3 * u * u * t * c1[k] + 3 * u * t * t * c2[k] + t * t * t * p2[k]));
    }
  }
  return { d: d + 'Z', pts };
}

function polygon(Q) {
  const pts = [];
  Q.forEach((p, i) => {
    const q = Q[(i + 1) % Q.length];
    for (let s = 0; s < 20; s++) pts.push([p[0] + ((q[0] - p[0]) * s) / 20, p[1] + ((q[1] - p[1]) * s) / 20]);
  });
  return { d: 'M' + Q.map(f).join(' L') + 'Z', pts };
}

// Neck, shoulder, chest, waist, hip and hem points; round bodies are a smooth curve through them,
// angular bodies are a polygon whose corners are softened by a round-joined stroke.
function torsoOutline(b) {
  const x = (w) => 150 - w / 2, X = (w) => 150 + w / 2, yb = b.yb;
  const hem = widthAt(b, yb), mid = widthAt(b, (b.waistY + yb) / 2);
  if (b.angular) {
    const Q = [[136, 204], [164, 204], [X(b.sh) - 12, 211], [X(b.sh), 234], [X(b.wa), b.waistY], [X(hem), yb - 6], [X(hem) - 12, yb],
      [x(hem) + 12, yb], [x(hem), yb - 6], [x(b.wa), b.waistY], [x(b.sh), 234], [x(b.sh) + 12, 211]];
    return { ...polygon(Q), soft: 14 };
  }
  const L = [[x(b.sh) + 12, 211], [x(b.sh), 236], [x(b.ch + b.bust * 6), 260], [x(b.wa), b.waistY], [x(mid), (b.waistY + yb) / 2],
    [x(hem) + 1, yb - 9], [x(hem) + 13, yb + 1]];
  const R = L.map(([px, py]) => [300 - px, py]);
  return { ...smoothClosed([[136, 204], [164, 204], ...R, ...[...L].reverse()]), soft: 0 };
}

// Half width of the drawn outline at height y.
function outlineHalfWidth(pts, y) {
  let best = 0, bd = 1e9;
  for (const [px, py] of pts) if (px > 150 && Math.abs(py - y) < bd) { bd = Math.abs(py - y); best = px - 150; }
  return best;
}

// Colours of the character wearing an outfit (applyLook). "own" keeps the character's palette.
function dress(colors, o) {
  const c = { ...colors };
  if (!o.top) return c;
  const bare = o.top === 'none' || o.top === 'swimsuit', shirt = bare ? c.skin : o.shirt;
  c.top = shirt;
  c.topS = bare ? c.skinS : darken(shirt, 0.15);
  c.hem = darken(shirt, 0.22);
  c.pants = o.pants;
  c.pantsS = darken(o.pants, 0.2);
  c.cuff = darken(o.pants, 0.1);
  c.sock = o.shoe === 'barefoot' || o.shoe === 'flipflop' ? c.skin : o.sock;
  c.shoe = o.shoeC || c.skin;
  return c;
}

// The palette a far limb is drawn with: every base fill becomes its shade (style guide section 7).
function farPalette(c, o) {
  const barefoot = o.shoe === 'barefoot' || o.shoe === 'flipflop';
  return { ...c, skin: c.skinS, top: c.topS, pants: c.pantsS, sock: barefoot ? c.skinS : c.sock,
    jacket: o.jacket && darken(o.jacket, 0.15) };
}

// Skeleton and body parameters for a body type (applyLook): shoulders and hips follow the body.
function rigFor(b, build, adultLeg) {
  const so = b.bust ? b.sh / 2 - 10 : b.sh / 2 - 16, sy = b.bust ? 231 : 227;
  const legLen = build.leg.map((v) => Math.round(v * b.legLen));
  const w = [Math.min(27 * b.leg * b.thigh, b.hp * 0.27 + 2), 24 * b.leg * (1 + (b.thigh - 1) * 0.35), 22 * b.leg];
  return {
    armL: { S: [150 - so, sy], L1: build.arm[0], L2: build.arm[1], r: 13 * b.arm },
    armR: { S: [150 + so, sy], L1: build.arm[0], L2: build.arm[1], r: 13 * b.arm },
    legL: { S: [150 - b.hp * 0.23, 342], L1: legLen[0], L2: legLen[1], w },
    legR: { S: [150 + b.hp * 0.23, 342], L1: legLen[0], L2: legLen[1], w },
    y0: 19 + adultLeg[0] + adultLeg[1] - (legLen[0] + legLen[1]),
  };
}

// A printed fabric (board shorts, swimsuit): a soft leaf motif tiled over the garment colour.
function printer(o) {
  if (!o.pattern) return { defs: '', printed: () => '' };
  const c = o.pattern;
  return {
    defs: `<defs><pattern id="print" patternUnits="userSpaceOnUse" width="34" height="34">` +
      `<path d="M5 26 Q9 10 24 7 Q20 22 5 26Z M9 22 Q14 15 20 11" ${ln(2.2, c)}/>` +
      `<path d="M26 30 Q30 24 33 22 M-1 13 Q2 8 6 6" ${ln(2.2, c)}/></pattern></defs>`,
    printed: (d) => `<path d="${d}" fill="url(#print)"/>`,
  };
}

// Shoe styles share one footprint (toe toward -x, sole at y 52) so they swap freely.
function shoeSVG(type, c, sock) {
  const base = `<path d="M15 52 L-30 52 Q-34 52 -34 48 Q-34 34 -19 33 L8 33 Q15 33 15 41Z" fill="${c}"/>`;
  if (type === 'barefoot' || type === 'flipflop') {
    const foot = `<path d="M12 50 L-27 50 Q-32 50 -32 46 Q-32 37 -20 36 L-4 35 L-4 22 L10 22 Q12 30 12 40Z" fill="${sock}"/><circle cx="-26" cy="44" r="5.5" fill="${sock}"/>`;
    if (type === 'barefoot') return foot;
    return `<path d="M15 54 L-32 54 Q-37 54 -37 50 L15 50Z" fill="${c}" stroke="${c}" stroke-width="3" stroke-linejoin="round"/>` + foot +
      `<path d="M-17 49 Q-12 38 -6 37 Q-1 40 0 49" ${ln(3, c)}/>`;
  }
  const sole = (col) => `<path d="M-33 48 L14 48 L14 52 L-30 52 Q-33 52 -33 49Z" fill="${col}" stroke="${col}" stroke-width="2" stroke-linejoin="round"/>`;
  if (type === 'oxford') return base + sole(lighten(c, 0.18)) + `<path d="M-11 37 L-3 36 M-9 41 L-1 40" ${ln(1.6, lighten(c, 0.3))}/>`;
  if (type === 'loafer') return base + `<path d="M-23 39 Q-16 35 -8 37" ${ln(3.2, darken(c, 0.3))}/>` + sole(darken(c, 0.35));
  if (type === 'sneaker') {
    return `<path d="M17 54 L-33 54 Q-38 54 -38 49 Q-38 31 -20 29 L9 29 Q17 29 17 39Z" fill="${c}"/>` +
      `<path d="M-37 46 L17 46 L17 54 L-33 54 Q-37 54 -37 50Z" fill="#E3D9F5" stroke="#E3D9F5" stroke-width="2" stroke-linejoin="round"/>` +
      `<path d="M-17 35 L-7 33 M-15 40 L-5 38" ${ln(2, '#C9BCE6')}/>`;
  }
  if (type === 'chelsea') {
    return `<path d="M15 52 L-30 52 Q-34 52 -34 48 Q-34 36 -20 34 L-12 34 L-12 16 Q-12 8 -4 8 L8 8 Q15 8 15 16Z" fill="${c}"/>` +
      `<path d="M-1 14 L7 14 L7 30 L-1 30Z" fill="${lighten(c, 0.18)}" stroke="${lighten(c, 0.18)}" stroke-width="3" stroke-linejoin="round"/>` + sole(lighten(c, 0.12));
  }
  return base;
}

// The character's own clothes (no outfit chosen): hem, buttons, straps, stripes. `body` is clipped
// to the torso; `collar` goes over the neck column.
function ownClothes(char, b, C, cid) {
  const yb = b.yb, clip = (a) => `<g clip-path="url(#${cid})">${a}</g>`;
  if (char === 'eric') {
    return {
      body: clip(`<path d="M60 236 Q150 230 240 236 M60 262 Q150 256 240 262 M60 288 Q150 282 240 288" ${ln(7, C.stripe)}/>` +
        `<path d="M118 270 Q150 262 182 270 L186 318 Q184 ${yb} 150 ${yb + 2} Q116 ${yb} 114 318Z" fill="${C.pants}" stroke="${C.pants}" stroke-width="6" stroke-linejoin="round"/>`) +
        `<path d="M122 272 Q120 240 126 212 M178 272 Q180 240 174 212" ${ln(9, C.pants)}/>` +
        `<circle cx="123" cy="270" r="5" fill="${C.accent}"/><circle cx="177" cy="270" r="5" fill="${C.accent}"/>` +
        `<path d="M136 290 Q150 296 164 290 L163 306 Q150 312 137 306Z" fill="${C.pantsS}"/>`,
      collar: `<path d="M130 205 Q150 222 170 205Z" fill="${C.skin}"/><path d="M129 205 Q150 226 171 205" ${ln(6, C.collar)}/>`,
    };
  }
  if (char === 'bastien') {
    const px = 150 - b.wa / 2 + 14;
    return {
      body: clip(`<rect x="0" y="${yb - 14}" width="300" height="30" fill="${C.hem}"/><path d="M150 262 L150 ${yb}" ${ln(3, C.hem)}/>` +
        `<path d="M${px} 300 L${px + 22} 300 M${300 - px} 300 L${278 - px} 300" ${ln(3, C.hem)}/>`) +
        `<circle cx="157" cy="276" r="3.6" fill="${C.accent}"/><circle cx="157" cy="296" r="3.6" fill="${C.accent}"/><circle cx="157" cy="316" r="3.6" fill="${C.accent}"/>`,
      collar: `<path d="M128 206 Q130 250 150 258 Q170 250 172 206Z" fill="${C.collar}" stroke="${C.collar}" stroke-width="8" stroke-linejoin="round"/>` +
        `<path d="M137 206 Q140 226 150 230 Q160 226 163 206Z" fill="${C.skinS}"/>`,
    };
  }
  return {
    body: clip(`<rect x="0" y="${yb - 14}" width="300" height="30" fill="${C.hem}"/>`),
    collar: `<path d="M128 207 Q150 246 172 207Z" fill="${C.skin}"/><path d="M128 205 Q150 218 172 205 L172 214 Q150 228 128 214Z" fill="${C.skinS}"/>` +
      `<path d="M127 206 Q150 250 173 206" ${ln(7, C.collar)}/>`,
  };
}

// An outfit's clothes on the torso: `body` is clipped to the outline, `collar` sits over the neck.
function outfitClothes(o, b, C, cid, printed, outline) {
  if (o.top === 'none') return { body: '', collar: '' };
  if (o.top === 'swimsuit') {
    const S = o.suit, sk = C.skin, t = outline.d, vb = b.bust ? 250 : 244;
    return {
      body: `<g clip-path="url(#${cid})"><path d="${t}" fill="${S}"/>${printed(t)}` +
        `<path d="M-20 190 L127 196 Q125 222 121 236 Q114 247 96 249 L-20 249Z M320 190 L173 196 Q175 222 179 236 Q186 247 204 249 L320 249Z" fill="${sk}"/>` +
        `<path d="M137 198 Q141 228 150 ${vb + 8} Q159 228 163 198Z" fill="${sk}" stroke="${sk}" stroke-width="4" stroke-linejoin="round"/>` +
        `<path d="M127 196 Q125 222 121 236 Q114 247 96 249 M173 196 Q175 222 179 236 Q186 247 204 249 M137 198 Q141 228 150 ${vb + 8} Q159 228 163 198" ${ln(2.5, darken(S, 0.12))}/></g>`,
      collar: '',
    };
  }
  const yb = b.yb, sh = o.shirt, shD = darken(sh, 0.16), J = o.jacket, JS = J && darken(J, 0.25), vEnd = J ? 284 : yb;
  let s = `<g clip-path="url(#${cid})">${J ? `<path d="M100 190 L200 190 L150 300Z" fill="${sh}"/>` : ''}`;
  let collar = '';
  if (o.top === 'shirt') {
    if (!o.tie) collar += `<path d="M139 204 Q150 236 161 204Z" fill="${C.skin}"/>`;
    s += `<path d="M150 228 L150 ${yb}" ${ln(2, shD)}/>`;
    if (o.tie) s += `<path d="M145.5 224 L154.5 224 L160 ${vEnd - 14} L150 ${vEnd - 2} L140 ${vEnd - 14}Z" fill="${o.tie}" stroke="${o.tie}" stroke-width="4" stroke-linejoin="round"/>`;
  }
  if (o.top === 'polo') s += `<rect x="0" y="${yb - 10}" width="300" height="20" rx="6" fill="${shD}"/>`;
  if (o.top === 'mockneck') {
    s += `<rect x="0" y="${yb - 14}" width="300" height="24" rx="8" fill="${darken(sh, 0.28)}"/><path d="M0 ${yb - 7} L300 ${yb - 7}" ${ln(1.6, darken(sh, 0.4))} stroke-dasharray="2 5"/>`;
  }
  if (J) {
    const nx = 24, pocket = 150 - b.wa / 2 + 12;
    s += `<path d="M-20 170 L${150 - nx} 202 L150 ${vEnd} L150 420 L-20 420Z" fill="${J}" stroke="${J}" stroke-width="8" stroke-linejoin="round"/>` +
      `<path d="M320 170 L${150 + nx} 202 L150 ${vEnd} L150 420 L320 420Z" fill="${J}" stroke="${J}" stroke-width="8" stroke-linejoin="round"/>` +
      `<path d="M${150 - nx} 202 L150 ${vEnd} L${150 - nx + 5} 258 L${150 - nx - 9} 222Z" fill="${JS}" stroke="${JS}" stroke-width="5" stroke-linejoin="round"/>` +
      `<path d="M${150 + nx} 202 L150 ${vEnd} L${150 + nx - 5} 258 L${150 + nx + 9} 222Z" fill="${JS}" stroke="${JS}" stroke-width="5" stroke-linejoin="round"/>` +
      `<path d="M150 ${vEnd} L150 420" ${ln(2.4, JS)}/><circle cx="154" cy="${vEnd + 16}" r="3.8" fill="${JS}"/>` +
      `<path d="M${pocket} 312 L${pocket + 22} 312 M${300 - pocket} 312 L${278 - pocket} 312 M162 250 L182 250" ${ln(3, JS)}/>`;
  }
  s += '</g>';
  const flap = (pts) => `<path d="${pts}" fill="${sh}" stroke="${sh}" stroke-width="5" stroke-linejoin="round"/>`;
  if (o.top === 'shirt') {
    collar += flap('M130 203 L149 214 L139 227Z M170 203 L151 214 L161 227Z');
    if (o.tie) collar += `<path d="M144.5 213 L155.5 213 L153.5 225 L146.5 225Z" fill="${o.tie}" stroke="${o.tie}" stroke-width="4" stroke-linejoin="round"/>`;
  }
  if (o.top === 'polo') {
    collar += `<path d="M141 204 Q150 222 159 204Z" fill="${C.skin}"/>` + flap('M128 203 L150 213 L136 227Z M172 203 L150 213 L164 227Z') +
      `<path d="M150 216 L150 246" ${ln(2.6, shD)}/><circle cx="150" cy="228" r="2.6" fill="${shD}"/><circle cx="150" cy="240" r="2.6" fill="${shD}"/>`;
  }
  if (o.top === 'mockneck') collar += `<rect x="131" y="184" width="38" height="28" rx="12" fill="${sh}"/><path d="M134 206 Q150 210 166 206" ${ln(2, darken(sh, 0.3))}/>`;
  return { body: s, collar };
}

// A jacket hangs over the hips: its sides sit on the drawn torso outline down to the hem, then
// follow the hip curve.
function jacketHem(o, b, outline) {
  if (!o.jacket) return '';
  const y0 = (b.waistY + b.yb) / 2, y1 = b.yb + 22, J = o.jacket, n = 10, side = [];
  for (let i = 0; i <= n; i++) {
    const y = y0 + ((y1 - 6 - y0) * i) / n, tw = outlineHalfWidth(outline.pts, Math.min(y, b.yb - 6));
    side.push([y <= b.yb - 6 ? tw : Math.max(tw, widthAt(b, y) / 2), y]);
  }
  const R = side.map(([w, y]) => `L${f([150 + w, y])}`).join(' '), wl = side[n][0];
  const Lf = side.slice().reverse().map(([w, y]) => `L${f([150 - w, y])}`).join(' ');
  return `<path d="M${f([150 - side[0][0], y0])} L${f([150 + side[0][0], y0])} ${R} Q${150 + wl} ${y1} ${150 + wl - 8} ${y1} L163 ${y1} L150 ${b.yb + 2} L137 ${y1} L${150 - wl + 8} ${y1} Q${150 - wl} ${y1} ${150 - wl} ${y1 - 6} ${Lf}Z" fill="${J}" stroke="${J}" stroke-width="2" stroke-linejoin="round"/>`;
}

// Torso part: clipped clothes over the outline, jacket hem last. Returns the neck collar separately.
function torsoParts(char, b, o, C) {
  const outline = torsoOutline(b), cid = 'torso-clip', { printed } = printer(o);
  const base = o.jacket || C.top;
  const clothes = o.top ? outfitClothes(o, b, C, cid, printed, outline) : ownClothes(char, b, C, cid);
  const soft = outline.soft ? ` stroke="${base}" stroke-width="${outline.soft}" stroke-linejoin="round"` : '';
  return {
    torso: `<clipPath id="${cid}"><path d="${outline.d}"/></clipPath><path d="${outline.d}" fill="${base}"${soft}/>` +
      clothes.body + jacketHem(o, b, outline),
    collar: clothes.collar,
  };
}

// Pelvis part: the hip block, following the same hip curve as the torso.
function pelvisSVG(b, o, C) {
  const wt = widthAt(b, 316) / 2, wm = widthAt(b, 334) / 2, h = b.hp / 2, l = 150 - h, r = 150 + h, { printed } = printer(o);
  if (o.top === 'swimsuit') {
    const d = `M${150 - wt} 312 L${150 + wt} 312 Q${150 + wm + 2} 322 ${150 + wm} 334 Q${150 + wm - 16} 352 162 370 Q150 376 138 370 Q${150 - wm + 16} 352 ${150 - wm} 334 Q${150 - wm - 2} 322 ${150 - wt} 312Z`;
    return `<path d="${d}" fill="${o.suit}" stroke="${o.suit}" stroke-width="3" stroke-linejoin="round"/>${printed(d)}`;
  }
  const d = `M${150 - wt} 316 L${150 + wt} 316 Q${150 + wm + 2} 334 ${r} ${HIP_Y} Q${r - 2} 368 ${r - 20} 374 L${l + 20} 374 Q${l + 2} 368 ${l} ${HIP_Y} Q${150 - wm - 2} 334 ${150 - wt} 316Z`;
  if (o.legwear === 'shorts') {
    return `<path d="${d}" fill="${C.pants}" stroke="${C.pants}" stroke-width="2" stroke-linejoin="round"/>${printed(d)}` +
      `<path d="M${150 - wt + 2} 322 L${150 + wt - 2} 322" ${ln(9, C.pantsS)}/>` +
      `<path d="M147 324 Q143 336 139 346 M153 324 Q157 336 161 346" ${ln(2.6, o.drawstring)}/><circle cx="150" cy="324" r="3.2" fill="${o.drawstring}"/>`;
  }
  return `<path d="${d}" fill="${C.pants}" stroke="${C.pants}" stroke-width="2" stroke-linejoin="round"/>` +
    `<path d="M${l + 9} 332 L${l + 31} 344 M${r - 9} 332 L${r - 31} 344" ${ln(3.5, C.cuff)}/>`;
}

// Fabric fillet between the thighs, so the seat never shows a notch.
function crotch(rig, fill) {
  const nw = rig.legL.w[0] - 3, ref = [150, 372];
  const edge = (L) => {
    const T = [L.S[0], L.S[1] - 12], dx = 0, dy = L.L1 + 12, l = Math.hypot(dx, dy), u = [dx / l, dy / l];
    let n = [-u[1], u[0]];
    if (n[0] * (ref[0] - T[0]) + n[1] * (ref[1] - T[1]) < 0) n = [-n[0], -n[1]];
    return { p: [T[0] + u[0] * 50 + n[0] * nw, T[1] + u[1] * 50 + n[1] * nw], u };
  };
  const [A, B, k] = [edge(rig.legL), edge(rig.legR), 22];
  const c1 = [A.p[0] - A.u[0] * k, A.p[1] - A.u[1] * k], c2 = [B.p[0] - B.u[0] * k, B.p[1] - B.u[1] * k];
  return `<path d="M${f(rig.legL.S)} L${f(A.p)} C${f(c1)} ${f(c2)} ${f(B.p)} L${f(rig.legR.S)}Z" fill="${fill}" stroke="${fill}" stroke-width="2" stroke-linejoin="round"/>`;
}

module.exports = { ln, f, darken, lighten, widthAt, torsoOutline, dress, farPalette, rigFor, printer, shoeSVG, torsoParts, pelvisSVG, crotch };
