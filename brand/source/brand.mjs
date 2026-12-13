import { C, doc, mark, shieldLock, shieldSolid, appIcon, wordmark, tagline, t, rect } from './brand-lib.mjs';

// ---------------------------------------------------------------- app icon
export function icon() {
  return doc(1024, 1024, appIcon(1024));
}

// ------------------------------------------------------------ standalone mark
export function markOnly(theme = 'dark') {
  const S = 1024;
  return doc(S, S, mark(512, 512, 780, theme));
}

// --------------------------------------------------------- horizontal lockup
const LOCK_D = 260;
const LOCK_X = 150;
const LOCK_W = 1000;
const LOCK_H = 400;
const LOCK_TX = 320;
const LOCK_SIZE = 92;

export function logo(theme = 'dark') {
  const b = [];
  b.push(mark(LOCK_X, LOCK_H / 2, LOCK_D, theme));
  b.push(wordmark(LOCK_TX, 228, LOCK_SIZE, theme));
  b.push(tagline(LOCK_TX + 4, 280, 25, theme));
  return doc(LOCK_W, LOCK_H, b.join('\n'));
}

// ------------------------------------------------------------ stacked lockup
const ST_W = 760;
const ST_SIZE = 78;

export function logoStacked(theme = 'dark') {
  const b = [];
  b.push(mark(ST_W / 2, 220, 300, theme));
  b.push(wordmark(ST_W / 2 - (6.6 * ST_SIZE) / 2, 500, ST_SIZE, theme));
  b.push(t(ST_W / 2, 556, 'Cybersecurity knowledge, grounded in evidence', { size: 21, fill: theme === 'dark' ? C.muted : '#334A63', anchor: 'middle', ls: 0.4 }));
  return doc(ST_W, 620, b.join('\n'));
}

// -------------------------------------------------------------- wordmark only
const WM_W = 1000;
const WM_SIZE = 120;

export function wordmarkOnly(theme = 'dark') {
  const x0 = (WM_W - 6.6 * WM_SIZE) / 2;
  return doc(WM_W, 240, wordmark(x0, 168, WM_SIZE, theme));
}

// --------------------------------------------------- logo on a navy card
export function logoCard() {
  const W = 1040;
  const H = 400;
  const b = [];
  b.push(rect(0, 0, W, H, { fill: '#071426', rx: 20 }));
  b.push(`<circle cx="200" cy="200" r="330" fill="url(#glow)"/>`);
  b.push(mark(160, 200, 240));
  b.push(wordmark(310, 236, 84));
  b.push(tagline(314, 286, 22));
  return doc(W, H, b.join('\n'));
}

// ------------------------------------------------------- GitHub social preview
export function social() {
  const W = 1280;
  const H = 640;
  const b = [];
  b.push(rect(0, 0, W, H, { fill: 'url(#iconBg)' }));
  b.push(`<circle cx="640" cy="250" r="360" fill="url(#glow)"/>`);
  b.push(mark(640, 236, 260));
  b.push(wordmark(640 - (6.6 * 64) / 2, 438, 64));
  b.push(t(640, 492, 'Retrieval-augmented cybersecurity guidance with auditable citations', { size: 23, fill: C.muted, anchor: 'middle' }));
  b.push(t(640, 552, 'Spring Boot 3.5  \u00b7  Spring AI 1.1  \u00b7  ChromaDB  \u00b7  Gemini  \u00b7  React Native', { size: 17, fill: C.muted2, anchor: 'middle' }));
  return doc(W, H, b.join('\n'));
}
