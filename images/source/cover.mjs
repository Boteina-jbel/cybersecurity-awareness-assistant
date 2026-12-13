import { C, MONO, svgDoc, box, t, tag, icon, arrow } from './lib.mjs';

function docCard(x, y, rotate, opacity = 1) {
  return `<g transform="rotate(${rotate} ${x + 60} ${y + 75})" opacity="${opacity}">
    ${box(x, y, 120, 150, { fill: C.panel, stroke: C.border, rx: 12 })}
    <rect x="${x + 16}" y="${y + 18}" width="44" height="6" rx="3" fill="${C.primary}" opacity="0.8"/>
    <rect x="${x + 16}" y="${y + 38}" width="88" height="5" rx="2.5" fill="${C.muted}" opacity="0.45"/>
    <rect x="${x + 16}" y="${y + 52}" width="76" height="5" rx="2.5" fill="${C.muted}" opacity="0.35"/>
    <rect x="${x + 16}" y="${y + 66}" width="84" height="5" rx="2.5" fill="${C.muted}" opacity="0.35"/>
    <rect x="${x + 16}" y="${y + 90}" width="30" height="30" rx="7" fill="rgba(0,229,168,0.14)"/>
    <path d="M${x + 26} ${y + 105} l5 5 l9 -10" stroke="${C.accent}" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
  </g>`;
}

function vectorGrid(cx, cy, cols, rows, gap, color = C.primary) {
  const out = [];
  const x0 = cx - ((cols - 1) * gap) / 2;
  const y0 = cy - ((rows - 1) * gap) / 2;
  for (let r = 0; r < rows; r += 1) {
    for (let c = 0; c < cols; c += 1) {
      const hot = r === Math.floor(rows / 2) && c === Math.floor(cols / 2);
      out.push(
        `<circle cx="${x0 + c * gap}" cy="${y0 + r * gap}" r="${hot ? 4.4 : 2.4}" fill="${color}" opacity="${hot ? 1 : 0.5}"/>`
      );
    }
  }
  return out.join('');
}

function chatBubble(x, y, w, h, scale = 1) {
  const out = [];
  out.push(box(x, y, w, h, { fill: C.panel, stroke: 'rgba(0,212,255,0.45)', sw: 1.3, rx: 18 * scale }));
  out.push(`<path d="M${x + 34} ${y + h} l0 ${22 * scale} l${26 * scale} ${-22 * scale} Z" fill="${C.panel}" stroke="rgba(0,212,255,0.45)" stroke-width="1.3"/>`);
  out.push(tag(x + 22 * scale, y + 18 * scale, 'GROUNDED', { size: 8.5 * scale, color: C.accent, bg: 'rgba(0,229,168,0.12)', h: 22 * scale }));
  const barX = x + 22 * scale;
  const barW = w - 44 * scale;
  [0.24, 0.42, 0.34].forEach((frac, i) => {
    out.push(`<rect x="${barX}" y="${y + (58 + i * 20) * scale}" width="${barW * frac}" height="${7 * scale}" rx="${3.5 * scale}" fill="${C.text}" opacity="${0.34 - i * 0.06}"/>`);
  });
  const chips = scale < 0.8 ? ['PHISH-001', 'AUTH-003'] : ['PHISH-001', 'AUTH-003', 'NET-002'];
  let cx = barX;
  chips.forEach((label, i) => {
    const w2 = (label.length * 5.4 + 16) * scale;
    out.push(box(cx, y + (128 + i * 0) * scale, w2, 24 * scale, { fill: 'rgba(0,212,255,0.12)', stroke: 'rgba(0,212,255,0.4)', rx: 12 * scale }));
    out.push(t(cx + w2 / 2, y + 144 * scale, label, { size: 7.6 * scale, fill: C.primary, anchor: 'middle', family: 'Cascadia Mono, Consolas, monospace' }));
    cx += w2 + 8 * scale;
  });
  return out.join('');
}

export function coverWide() {
  const W = 1600;
  const H = 840;
  const b = [];

  b.push(t(90, 110, 'CYBERGUARD AI  ·  RAG CASE STUDY', { size: 12, fill: C.primary, weight: 700, ls: 3.2 }));
  b.push(t(90, 215, 'Grounding Cybersecurity', { size: 60, weight: 700 }));
  b.push(t(90, 283, 'Advice in Evidence', { size: 60, weight: 700 }));
  b.push(t(90, 345, 'Building a citation-first assistant with Spring Boot,', { size: 19, fill: C.muted }));
  b.push(t(90, 373, 'Spring AI, ChromaDB, Gemini, and React Native.', { size: 19, fill: C.muted }));
  b.push(`<line x1="90" y1="410" x2="430" y2="410" stroke="${C.primary}" stroke-opacity="0.45" stroke-width="2"/>`);
  b.push(tag(90, 434, '31 documents', { size: 10.5, h: 30, color: C.primary, bg: 'rgba(0,212,255,0.12)' }));
  b.push(tag(200, 434, '1,958 chunks', { size: 10.5, h: 30, color: C.accent, bg: 'rgba(0,229,168,0.12)' }));
  b.push(tag(310, 434, 'cited answers', { size: 10.5, h: 30, color: C.text, bg: 'rgba(244,248,252,0.08)' }));
  b.push(`<line x1="90" y1="668" x2="640" y2="668" stroke="${C.borderSoft}" stroke-width="1"/>`);
  b.push(t(90, 694, 'STACK', { size: 9, fill: C.muted2, weight: 700, ls: 2.4 }));
  b.push(t(90, 720, 'Spring Boot 3.5 · Spring AI 1.1 · ChromaDB 1.0 · Gemini · React Native 0.88 · Expo', { size: 11.5, fill: C.muted }));
  b.push(t(90, 788, 'Defensive guidance · auditable sources · measured with RAGAS', { size: 11, fill: C.muted2 }));

  // Right-hand composition
  b.push(icon('shield', 958, 380, 110, C.primary, 2).replace('<g ', '<g opacity="0.07" '));
  b.push(docCard(872, 316, -8));
  b.push(docCard(892, 304, -3));
  b.push(docCard(912, 292, 3));
  b.push(t(962, 270, 'verified corpus', { size: 10, fill: C.muted, anchor: 'middle' }));
  b.push(t(1114, 476, '768-d vectors', { size: 10, fill: C.muted, anchor: 'middle' }));
  b.push(vectorGrid(1114, 396, 5, 5, 19));
  b.push(arrow(1052, 366, 1076, 366, { w: 1.6 }));
  b.push(arrow(1160, 366, 1190, 366, { w: 1.6 }));
  b.push(`<ellipse cx="1350" cy="350" rx="210" ry="150" fill="url(#glowPrimary)"/>`);

  b.push(chatBubble(1200, 252, 300, 190, 1));

  return svgDoc(W, H, b.join('\n'));
}

export function coverDevto() {
  const W = 1000;
  const H = 420;
  const b = [];

  b.push(t(60, 54, 'CYBERGUARD AI  ·  RAG CASE STUDY', { size: 9.5, fill: C.primary, weight: 700, ls: 2.6 }));
  b.push(t(60, 122, 'Grounding Cybersecurity', { size: 35, weight: 700 }));
  b.push(t(60, 162, 'Advice in Evidence', { size: 35, weight: 700 }));
  b.push(t(60, 196, 'A citation-first assistant built with Spring Boot,', { size: 12.5, fill: C.muted }));
  b.push(t(60, 214, 'Spring AI, ChromaDB, Gemini and React Native.', { size: 12.5, fill: C.muted }));
  b.push(tag(60, 238, '31 documents', { size: 8.6, h: 24, color: C.primary, bg: 'rgba(0,212,255,0.12)' }));
  b.push(tag(154, 238, '1,958 chunks', { size: 8.6, h: 24, color: C.accent, bg: 'rgba(0,229,168,0.12)' }));
  b.push(tag(248, 238, 'RAGAS-evaluated', { size: 8.6, h: 24, color: C.text, bg: 'rgba(244,248,252,0.08)' }));
  b.push(t(60, 372, 'Cited answers · defensive guidance only', { size: 9, fill: C.muted2 }));

  b.push(icon('shield', 876, 108, 44, C.primary, 2).replace('<g ', '<g opacity="0.3" '));
  b.push(vectorGrid(876, 108, 3, 3, 10));
  b.push(t(876, 168, '768-d vectors', { size: 7.5, fill: C.muted2, anchor: 'middle' }));

  b.push(box(700, 214, 250, 140, { fill: C.panel, stroke: 'rgba(0,212,255,0.4)', rx: 14 }));
  b.push(tag(716, 226, 'GROUNDED', { size: 7, color: C.accent, bg: 'rgba(0,229,168,0.12)', h: 18 }));
  b.push(`<rect x="716" y="258" width="186" height="6" rx="3" fill="${C.text}" opacity="0.32"/>`);
  b.push(`<rect x="716" y="274" width="142" height="6" rx="3" fill="${C.text}" opacity="0.24"/>`);
  b.push(`<rect x="716" y="290" width="164" height="6" rx="3" fill="${C.text}" opacity="0.18"/>`);
  b.push(box(716, 310, 78, 22, { fill: 'rgba(0,212,255,0.12)', stroke: 'rgba(0,212,255,0.4)', rx: 11 }));
  b.push(t(755, 325, 'PHISH-001', { size: 7, fill: C.primary, anchor: 'middle', family: MONO }));
  b.push(box(802, 310, 72, 22, { fill: 'rgba(0,212,255,0.12)', stroke: 'rgba(0,212,255,0.4)', rx: 11 }));
  b.push(t(838, 325, 'AUTH-003', { size: 7, fill: C.primary, anchor: 'middle', family: MONO }));

  return svgDoc(W, H, b.join('\n'));
}
