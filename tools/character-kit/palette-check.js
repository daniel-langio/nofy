#!/usr/bin/env node
// Checks the character palettes against the style guide (docs/character-style-guide.md, section 7):
//   - a shade is its base mixed about 15-25% toward deep purple #2A0E5A (tolerance 10-30%) and darker
//   - characters of one lineup do not share a main clothing hue
// Findings are WARNINGs; --strict makes them fail the run.
//
//   node tools/character-kit/palette-check.js [--strict]
const path = require('path');
const fs = require('fs');

const DEEP_PURPLE = '#2A0E5A';
const SHADE_RANGE = [0.1, 0.3];
const hexRGB = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));

// How far from base toward deep purple the shade lies, by least squares over the three channels.
function mixRatio(base, shade) {
  const [A, B, T] = [hexRGB(base), hexRGB(shade), hexRGB(DEEP_PURPLE)];
  let num = 0, den = 0;
  for (let i = 0; i < 3; i++) { num += (A[i] - B[i]) * (A[i] - T[i]); den += (A[i] - T[i]) ** 2; }
  return num / den;
}

const luma = (h) => hexRGB(h).reduce((s, v, i) => s + v * [0.2126, 0.7152, 0.0722][i], 0);

function hsl(hex) {
  const [r, g, b] = hexRGB(hex).map((v) => v / 255), max = Math.max(r, g, b), min = Math.min(r, g, b), d = max - min;
  let h = 0;
  if (d) h = max === r ? ((g - b) / d) % 6 : max === g ? (b - r) / d + 2 : (r - g) / d + 4;
  return { h: (h * 60 + 360) % 360, s: max ? d / max : 0, l: (max + min) / 2 };
}

const CLOTHING = ['top', 'pants'];
const HUE_GAP = 20, LIGHTNESS_GAP = 0.2, MIN_SATURATION = 0.25;

// Pairs of characters whose clothing shares a hue (same hue, similar lightness, both saturated).
function lineupClashes(characters) {
  const out = [], ids = Object.keys(characters);
  for (let i = 0; i < ids.length; i++) {
    for (let j = i + 1; j < ids.length; j++) {
      for (const a of CLOTHING) for (const b of CLOTHING) {
        const [ca, cb] = [characters[ids[i]].colors[a], characters[ids[j]].colors[b]];
        const [x, y] = [hsl(ca), hsl(cb)], gap = Math.min(Math.abs(x.h - y.h), 360 - Math.abs(x.h - y.h));
        if (gap < HUE_GAP && Math.abs(x.l - y.l) < LIGHTNESS_GAP && x.s > MIN_SATURATION && y.s > MIN_SATURATION) {
          out.push(`${ids[i]}.${a} ${ca} and ${ids[j]}.${b} ${cb} share a hue (${Math.round(gap)} degrees apart)`);
        }
      }
    }
  }
  return out;
}

// Base/shade pairs of one palette that break the shade rule.
function shadeProblems(colors) {
  const out = [];
  for (const key of Object.keys(colors)) {
    const shade = colors[key + 'S'];
    if (!shade) continue;
    const t = mixRatio(colors[key], shade);
    if (luma(shade) >= luma(colors[key])) out.push(`${key} ${colors[key]} -> ${key}S ${shade} is not darker`);
    else if (t < SHADE_RANGE[0] || t > SHADE_RANGE[1]) out.push(`${key} ${colors[key]} -> ${key}S ${shade} is mixed ${Math.round(t * 100)}% toward ${DEEP_PURPLE}`);
  }
  return out;
}

module.exports = { mixRatio, shadeProblems, lineupClashes, DEEP_PURPLE };

if (require.main === module) {
  const characters = JSON.parse(fs.readFileSync(path.resolve(__dirname, '../../assets/data/character-kit/characters.json'), 'utf8')).characters;
  const warnings = [];
  for (const id of Object.keys(characters)) shadeProblems(characters[id].colors).forEach((m) => warnings.push(`${id}: ${m}`));
  lineupClashes(characters).forEach((m) => warnings.push(`lineup: ${m}`));
  warnings.forEach((m) => console.log('WARNING', m));
  console.log(`${warnings.length} warning(s)`);
  if (warnings.length && process.argv.includes('--strict')) process.exit(1);
}
