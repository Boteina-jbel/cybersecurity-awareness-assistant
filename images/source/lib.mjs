// Shared SVG helpers for the CyberGuard AI technical-post figures.
export const C = {
  bg: '#071426',
  bg2: '#04101F',
  panel: '#0B1F36',
  panel2: '#0E2742',
  elev: '#112A46',
  border: '#1C3B5E',
  borderSoft: '#16314F',
  primary: '#00D4FF',
  accent: '#00E5A8',
  text: '#F4F8FC',
  muted: '#94A3B8',
  muted2: '#64748B',
  warning: '#F59E0B',
  danger: '#FF5C77',
  purple: '#A855F7',
  white: '#FFFFFF',
};

export const FONT = 'Segoe UI, Helvetica, Arial, sans-serif';
export const MONO = 'Cascadia Mono, Consolas, monospace';

export const MARKER_COLORS = {
  primary: C.primary,
  accent: C.accent,
  muted: C.muted2,
  warning: C.warning,
  danger: C.danger,
  purple: C.purple,
  text: C.text,
};

export const esc = (s) =>
  String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

export function t(x, y, str, o = {}) {
  const {
    size = 12,
    fill = C.text,
    weight = 400,
    anchor = 'start',
    family = FONT,
    opacity = 1,
    ls = 0,
    italic = false,
  } = o;
  return `<text x="${x}" y="${y}" font-family="${family}" font-size="${size}" font-weight="${weight}" fill="${fill}" text-anchor="${anchor}" opacity="${opacity}" letter-spacing="${ls}"${italic ? ' font-style="italic"' : ''}>${esc(str)}</text>`;
}

export function lines(x, y, arr, o = {}) {
  const { lh = 16 } = o;
  return arr.map((s, i) => t(x, y + i * lh, s, o)).join('');
}

export function box(x, y, w, h, o = {}) {
  const {
    fill = C.panel,
    stroke = C.border,
    sw = 1,
    rx = 14,
    dash = null,
    opacity = 1,
  } = o;
  return `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${rx}" fill="${fill}" stroke="${stroke}" stroke-width="${sw}"${dash ? ` stroke-dasharray="${dash}"` : ''} opacity="${opacity}"/>`;
}

const markerDefs = Object.entries(MARKER_COLORS)
  .map(
    ([k, color]) =>
      `<marker id="ah-${k}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7.5" markerHeight="7.5" markerUnits="userSpaceOnUse" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="${color}"/></marker>`
  )
  .join('');

export const DEFS = `
  <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="${C.bg}"/>
    <stop offset="1" stop-color="${C.bg2}"/>
  </linearGradient>
  <radialGradient id="glowPrimary" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="${C.primary}" stop-opacity="0.12"/>
    <stop offset="1" stop-color="${C.primary}" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="glowAccent" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0" stop-color="${C.accent}" stop-opacity="0.1"/>
    <stop offset="1" stop-color="${C.accent}" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="hero" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#0D2D4E"/>
    <stop offset="1" stop-color="#0A1F38"/>
  </linearGradient>
  <linearGradient id="barRetrieval" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#37E2FF"/>
    <stop offset="1" stop-color="#0A8FB0"/>
  </linearGradient>
  <linearGradient id="barGeneration" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#3DFFCE"/>
    <stop offset="1" stop-color="#0A9E79"/>
  </linearGradient>
  <pattern id="dotgrid" width="22" height="22" patternUnits="userSpaceOnUse">
    <circle cx="1.2" cy="1.2" r="1.2" fill="${C.primary}" fill-opacity="0.13"/>
  </pattern>
  ${markerDefs}
`;

export function svgDoc(w, h, body) {
  return `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">
<defs>${DEFS}</defs>
<rect width="${w}" height="${h}" fill="url(#bg)"/>
<rect width="${w}" height="${h}" fill="url(#dotgrid)"/>
<ellipse cx="${w * 0.18}" cy="${h * 0.05}" rx="${w * 0.42}" ry="${h * 0.42}" fill="url(#glowPrimary)"/>
<ellipse cx="${w * 0.92}" cy="${h * 0.78}" rx="${w * 0.3}" ry="${h * 0.42}" fill="url(#glowAccent)"/>
${body}
</svg>`;
}

// Flat background, no pattern: better for platform re-compression and small text.
export function svgDocFlat(w, h, body) {
  return `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">
<defs>${DEFS}</defs>
<rect width="${w}" height="${h}" fill="url(#bg)"/>
<ellipse cx="${w * 0.12}" cy="0" rx="${w * 0.5}" ry="${h * 0.55}" fill="url(#glowPrimary)"/>
<ellipse cx="${w * 0.95}" cy="${h}" rx="${w * 0.35}" ry="${h * 0.4}" fill="url(#glowAccent)"/>
${body}
</svg>`;
}

export function smallHeader(w, n, title, sub) {
  return [
    t(32, 36, `CYBERGUARD AI  \u00b7  FIGURE ${n}`, { size: 10, fill: C.primary, weight: 700, ls: 2 }),
    t(32, 76, title, { size: 27, fill: C.text, weight: 700 }),
    t(32, 100, sub, { size: 12.5, fill: C.muted }),
  ].join('');
}

export function arrow(x1, y1, x2, y2, o = {}) {
  const { key = 'primary', w = 1.7, dash = null, both = false, end = true } = o;
  const color = MARKER_COLORS[key];
  return `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${color}" stroke-width="${w}" stroke-linecap="round"${
    dash ? ` stroke-dasharray="${dash}"` : ''
  }${both ? ` marker-start="url(#ah-${key})"` : ''}${
    end ? ` marker-end="url(#ah-${key})"` : ''
  }/>`;
}

export function tag(x, y, label, o = {}) {
  const {
    size = 8.5,
    color = C.primary,
    bg = 'rgba(0,212,255,0.12)',
    h = 20,
    bold = true,
    anchor = 'start',
  } = o;
  const w = Math.round(label.length * size * 0.6 + 18);
  const left = anchor === 'middle' ? x - w / 2 : anchor === 'end' ? x - w : x;
  return `<rect x="${left}" y="${y}" width="${w}" height="${h}" rx="${h / 2}" fill="${bg}"/>${t(
    left + w / 2,
    y + h * 0.69,
    label,
    { size, fill: color, weight: bold ? 700 : 400, anchor: 'middle' }
  )}`;
}

export function header(w, n, title, sub, badge, badgeColor = C.muted) {
  const out = [];
  out.push(t(60, 58, `CYBERGUARD AI  \u00b7  FIGURE ${n}`, {
    size: 11,
    fill: C.primary,
    weight: 700,
    ls: 2.4,
  }));
  out.push(t(60, 104, title, { size: 31, fill: C.text, weight: 700 }));
  out.push(t(60, 132, sub, { size: 12.5, fill: C.muted }));
  if (badge) {
    const size = 9.5;
    const bw = Math.round(badge.length * size * 0.6 + 26);
    out.push(
      `<rect x="${w - 60 - bw}" y="38" width="${bw}" height="30" rx="15" fill="${C.panel}" stroke="${C.border}"/>`,
      t(w - 60 - bw / 2, 57.5, badge, { size, fill: badgeColor, anchor: 'middle', weight: 600 })
    );
  }
  return out.join('');
}

export function wrap(text, maxChars) {
  const words = String(text).split(/\s+/);
  const out = [];
  let line = '';
  for (const word of words) {
    if (!line) line = word;
    else if ((line + ' ' + word).length <= maxChars) line += ' ' + word;
    else {
      out.push(line);
      line = word;
    }
  }
  if (line) out.push(line);
  return out;
}

// Minimal stroke icons. (x, y) is the icon centre.
export function icon(name, x, y, s, color = C.primary, sw = 1.6) {
  const open = `<g transform="translate(${x} ${y})" fill="none" stroke="${color}" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round">`;
  const close = '</g>';
  switch (name) {
    case 'shield':
      return `${open}<path d="M0 ${-s} L${s * 0.82} ${-s * 0.62} V${s * 0.02} C${s * 0.82} ${s * 0.52} ${s * 0.4} ${s * 0.84} 0 ${s} C${-s * 0.4} ${s * 0.84} ${-s * 0.82} ${s * 0.52} ${-s * 0.82} ${s * 0.02} V${-s * 0.62} Z"/></g>`;
    case 'db':
      return `${open}<ellipse cx="0" cy="${-s * 0.68}" rx="${s * 0.78}" ry="${s * 0.28}"/><path d="M${-s * 0.78} ${-s * 0.68} V${s * 0.52} C${-s * 0.78} ${s * 0.78} ${-s * 0.42} ${s * 0.92} 0 ${s * 0.92} C${s * 0.42} ${s * 0.92} ${s * 0.78} ${s * 0.78} ${s * 0.78} ${s * 0.52} V${-s * 0.68}"/><path d="M${-s * 0.78} ${-s * 0.18} C${-s * 0.78} ${s * 0.08} ${-s * 0.42} ${s * 0.22} 0 ${s * 0.22} C${s * 0.42} ${s * 0.22} ${s * 0.78} ${s * 0.08} ${s * 0.78} ${-s * 0.18}"/></g>`;
    case 'cloud':
      return `${open}<path d="M${-s * 0.75} ${s * 0.42} H${s * 0.58} C${s * 0.92} ${s * 0.42} ${s} ${-s * 0.02} ${s * 0.7} ${-s * 0.16} C${s * 0.68} ${-s * 0.62} ${s * 0.1} ${-s * 0.8} ${-s * 0.16} ${-s * 0.4} C${-s * 0.72} ${-s * 0.5} ${-s} ${-s * 0.02} ${-s * 0.75} ${s * 0.42} Z"/></g>`;
    case 'doc':
      return `${open}<path d="M${-s * 0.6} ${-s * 0.86} H${s * 0.18} L${s * 0.62} ${-s * 0.42} V${s * 0.86} H${-s * 0.6} Z"/><path d="M${s * 0.18} ${-s * 0.86} V${-s * 0.42} H${s * 0.62}"/><path d="M${-s * 0.3} ${s * 0.1} H${s * 0.32} M${-s * 0.3} ${s * 0.42} H${s * 0.32}"/></g>`;
    case 'lock':
      return `${open}<rect x="${-s * 0.62}" y="${-s * 0.06}" width="${s * 1.24}" height="${s * 0.92}" rx="${s * 0.18}"/><path d="M${-s * 0.36} ${-s * 0.06} V${-s * 0.34} C${-s * 0.36} ${-s * 0.82} ${s * 0.36} ${-s * 0.82} ${s * 0.36} ${-s * 0.34} V${-s * 0.06}"/></g>`;
    case 'search':
      return `${open}<circle cx="${-s * 0.16}" cy="${-s * 0.16}" r="${s * 0.56}"/><path d="M${s * 0.26} ${s * 0.26} L${s * 0.78} ${s * 0.78}"/></g>`;
    case 'chat':
      return `${open}<path d="M${-s * 0.85} ${-s * 0.62} H${s * 0.85} V${s * 0.36} H${-s * 0.1} L${-s * 0.5} ${s * 0.74} V${s * 0.36} H${-s * 0.85} Z"/><path d="M${-s * 0.5} ${-s * 0.24} H${s * 0.5} M${-s * 0.5} ${s * 0.04} H${s * 0.2}"/></g>`;
    case 'check':
      return `${open}<circle cx="0" cy="0" r="${s * 0.86}"/><path d="M${-s * 0.42} 0 L${-s * 0.06} ${s * 0.36} L${s * 0.46} ${-s * 0.34}"/></g>`;
    case 'warn':
      return `${open}<path d="M0 ${-s * 0.8} L${s * 0.86} ${s * 0.7} H${-s * 0.86} Z"/><path d="M0 ${-s * 0.28} V${s * 0.18}"/><circle cx="0" cy="${s * 0.44}" r="${s * 0.05}" fill="${color}"/></g>`;
    case 'layers':
      return `${open}<path d="M0 ${-s * 0.7} L${s * 0.86} ${-s * 0.28} L0 ${s * 0.14} L${-s * 0.86} ${-s * 0.28} Z"/><path d="M${-s * 0.86} ${s * 0.16} L0 ${s * 0.58} L${s * 0.86} ${s * 0.16}"/></g>`;
    case 'route':
      return `${open}<circle cx="${-s * 0.72}" cy="${-s * 0.46}" r="${s * 0.26}"/><circle cx="${s * 0.72}" cy="${s * 0.46}" r="${s * 0.26}"/><path d="M${-s * 0.46} ${-s * 0.3} C${s * 0.1} ${-s * 0.1} ${s * 0.1} ${s * 0.1} ${s * 0.46} ${s * 0.3}"/></g>`;
    default:
      return '';
  }
}
