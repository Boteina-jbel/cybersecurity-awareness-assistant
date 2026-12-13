// Shared helpers for the CyberGuard AI brand assets.
export const C = {
  bg: '#071426',
  bg2: '#0A1E33',
  ink: '#071426',
  primary: '#00D4FF',
  primaryDeep: '#00708C',
  accent: '#00E5A8',
  text: '#F4F8FC',
  muted: '#94A3B8',
  muted2: '#64748B',
};

export const FONT = 'Segoe UI, Helvetica, Arial, sans-serif';

export const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

export function t(x, y, str, o = {}) {
  const { size = 12, fill = C.text, weight = 400, anchor = 'start', ls = 0, family = FONT } = o;
  return `<text x="${x}" y="${y}" font-family="${family}" font-size="${size}" font-weight="${weight}" fill="${fill}" text-anchor="${anchor}" letter-spacing="${ls}">${esc(str)}</text>`;
}

export function rect(x, y, w, h, o = {}) {
  const { fill = 'none', stroke = 'none', sw = 1, rx = 0, opacity = 1 } = o;
  return `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${rx}" fill="${fill}" stroke="${stroke}" stroke-width="${sw}" opacity="${opacity}"/>`;
}

export const DEFS = `
  <linearGradient id="badgeFill" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#0A5C79"/>
    <stop offset="1" stop-color="#07373F"/>
  </linearGradient>
  <linearGradient id="badgeFillLight" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#BDECFB"/>
    <stop offset="1" stop-color="#B6F2E2"/>
  </linearGradient>
  <linearGradient id="iconBg" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#0E3452"/>
    <stop offset="0.55" stop-color="#071426"/>
    <stop offset="1" stop-color="#04101F"/>
  </linearGradient>
  <radialGradient id="glow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="#00D4FF" stop-opacity="0.22"/>
    <stop offset="0.6" stop-color="#00D4FF" stop-opacity="0.05"/>
    <stop offset="1" stop-color="#00D4FF" stop-opacity="0"/>
  </radialGradient>
`;

// Shield with a padlock cut into it. (cx, cy) is the centre, s the half-height.
export function shieldLock(cx, cy, s, color, sw = 8) {
  const shield = `M0 ${-s} L${s * 0.82} ${-s * 0.62} V${s * 0.02} C${s * 0.82} ${s * 0.52} ${s * 0.4} ${s * 0.84} 0 ${s} C${-s * 0.4} ${s * 0.84} ${-s * 0.82} ${s * 0.52} ${-s * 0.82} ${s * 0.02} V${-s * 0.62} Z`;
  const lock = [
    `M${-s * 0.26} ${s * 0.1} H${s * 0.26} V${s * 0.46} H${-s * 0.26} Z`,
    `M${-s * 0.15} ${s * 0.1} V${-s * 0.06} C${-s * 0.15} ${-s * 0.28} ${s * 0.15} ${-s * 0.28} ${s * 0.15} ${-s * 0.06} V${s * 0.1}`,
  ].join(' ');
  return `<g transform="translate(${cx} ${cy})" fill="none" stroke="${color}" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round">` +
    `<path d="${shield}"/>` +
    `<path d="${lock}"/>` +
    `<circle cx="0" cy="${s * 0.3}" r="${s * 0.055}" fill="${color}" stroke="none"/>` +
    `</g>`;
}

// Solid (filled) shield with a padlock knocked out of it. Reads at 32 px.
export function shieldSolid(cx, cy, s, fill, cut, sw) {
  const shield = `M0 ${-s} L${s * 0.82} ${-s * 0.62} V${s * 0.02} C${s * 0.82} ${s * 0.52} ${s * 0.4} ${s * 0.84} 0 ${s} C${-s * 0.4} ${s * 0.84} ${-s * 0.82} ${s * 0.52} ${-s * 0.82} ${s * 0.02} V${-s * 0.62} Z`;
  const lock = `M${-s * 0.25} ${s * 0.12} H${s * 0.25} V${s * 0.44} H${-s * 0.25} Z ` +
    `M${-s * 0.14} ${s * 0.12} V${-s * 0.02} C${-s * 0.14} ${-s * 0.24} ${s * 0.14} ${-s * 0.24} ${s * 0.14} ${-s * 0.02} V${s * 0.12}`;
  return `<g transform="translate(${cx} ${cy})">` +
    `<path d="${shield}" fill="${fill}"/>` +
    `<path d="${lock}" fill="none" stroke="${cut}" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round"/>` +
    `</g>`;
}

// The app mark: circular ring, rounded-square badge, shield-lock inside.
export function mark(cx, cy, d, theme = 'dark') {
  const dark = theme === 'dark';
  const badge = d * 0.86;
  const half = badge / 2;
  const ringColor = dark ? 'rgba(0,212,255,0.40)' : 'rgba(0,144,184,0.45)';
  const ringFill = dark ? '#071F31' : '#EDF9FE';
  const badgeFill = dark ? 'url(#badgeFill)' : 'url(#badgeFillLight)';
  const badgeStroke = dark ? C.primary : '#0B7E9E';
  const glyph = dark ? C.primary : C.ink;

  return [
    `<circle cx="${cx}" cy="${cy}" r="${badge * 0.685}" fill="${ringFill}" stroke="${ringColor}" stroke-width="${Math.max(1, d * 0.005)}"/>`,
    rect(cx - half, cy - half, badge, badge, {
      fill: badgeFill,
      stroke: badgeStroke,
      sw: Math.max(1.4, d * 0.008),
      rx: badge * 0.3,
    }),
    shieldLock(cx, cy + badge * 0.01, badge * 0.3, glyph, Math.max(1.6, d * 0.011)),
  ].join('');
}

// App icon: no outer ring, solid shield. Built to stay readable at 32 px.
export function appIcon(S) {
  const badge = S * 0.66;
  const half = badge / 2;
  const cyan = C.primary;
  const night = '#062A3C';
  return [
    rect(0, 0, S, S, { fill: 'url(#iconBg)', rx: S * 0.225 }),
    `<circle cx="${S / 2}" cy="${S / 2}" r="${S * 0.44}" fill="url(#glow)"/>`,
    rect(S / 2 - half, S / 2 - half, badge, badge, {
      fill: '#073B4F',
      stroke: cyan,
      sw: S * 0.014,
      rx: badge * 0.28,
    }),
    shieldSolid(S / 2, S / 2 + S * 0.008, S * 0.19, cyan, night, S * 0.026),
  ].join('');
}

export function doc(w, h, body) {
  return `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">
<defs>${DEFS}</defs>
${body}
</svg>`;
}

export function wordmark(x, y, size, theme = 'dark') {
  const dark = theme === 'dark';
  const main = dark ? C.text : C.ink;
  const accent = dark ? C.primary : C.primaryDeep;
  return [
    t(x, y, 'CyberGuard', { size, fill: main, weight: 700, ls: -size * 0.02 }),
    t(x + size * 5.5, y, 'AI', { size, fill: accent, weight: 700, ls: -size * 0.02 }),
  ].join('');
}

export function tagline(x, y, size, theme = 'dark') {
  const fill = theme === 'dark' ? C.muted : '#334A63';
  return t(x, y, 'Cybersecurity knowledge, grounded in evidence', { size, fill, ls: size * 0.02 });
}
