import { C, MONO, svgDoc, box, t, lines, tag, header, icon } from './lib.mjs';

const W = 1600;
const H = 1000;
const PW = 360;
const PH = 720;
const PY = 170;

function statusBar(x, y) {
  const out = [];
  out.push(t(x + 30, y + 30, '9:41', { size: 9, weight: 600 }));
  for (let i = 0; i < 4; i += 1) {
    out.push(`<rect x="${x + 282 + i * 4}" y="${y + 28 - i * 2}" width="2.6" height="${4 + i * 2}" rx="1" fill="${C.text}"/>`);
  }
  out.push(`<rect x="${x + 306}" y="${y + 22}" width="18" height="9" rx="2.5" fill="none" stroke="${C.text}" stroke-opacity="0.7"/>`);
  out.push(`<rect x="${x + 308}" y="${y + 24}" width="12" height="5" rx="1.2" fill="${C.text}"/>`);
  return out.join('');
}

function tabBar(x, y, active) {
  const out = [`<line x1="${x + 12}" y1="${y}" x2="${x + 348}" y2="${y}" stroke="${C.borderSoft}"/>`];
  const items = ['Home', 'Chat', 'Knowledge', 'History', 'Profile'];
  items.forEach((label, i) => {
    const cx = x + 12 + (i + 0.5) * (336 / 5);
    const on = label === active;
    const color = on ? C.primary : C.muted2;
    out.push(`<circle cx="${cx}" cy="${y + 20}" r="${on ? 4 : 3.4}" fill="${on ? color : 'none'}" stroke="${color}" stroke-width="1.3"/>`);
    out.push(t(cx, y + 38, label, { size: 6.4, fill: color, anchor: 'middle', weight: on ? 600 : 400 }));
  });
  return out.join('');
}

function phoneFrame(x, y) {
  return [
    box(x, y, PW, PH, { fill: '#091A2E', stroke: C.border, sw: 1.2, rx: 38 }),
    box(x + 11, y + 11, PW - 22, PH - 22, { fill: C.bg, stroke: '#12304F', sw: 1, rx: 29 }),
    box(x + 128, y + 20, 104, 13, { fill: '#091A2E', rx: 7 }),
    statusBar(x + 12, y + 12),
  ].join('');
}

function homeScreen(x, y) {
  const o = [];
  o.push(t(x + 28, y + 78, 'Welcome back,', { size: 9, fill: C.muted }));
  o.push(t(x + 28, y + 97, 'Amina', { size: 16, weight: 700 }));
  o.push(tag(x + 236, y + 74, '● RAG ACTIVE', { size: 7, color: C.accent, bg: 'rgba(0,229,168,0.12)', h: 18 }));

  // Hero
  o.push(box(x + 28, y + 112, 280, 148, { fill: 'url(#hero)', stroke: 'rgba(0,212,255,0.35)', rx: 16 }));
  o.push(t(x + 44, y + 132, 'CISA · NIST · OWASP · ENISA', { size: 6.6, fill: C.primary }));
  o.push(icon('shield', x + 51, y + 152, 9, C.primary));
  o.push(lines(x + 44, y + 176, ['Ask CyberGuard AI', 'Anything'], { size: 14, weight: 700, lh: 17 }));
  o.push(lines(x + 44, y + 212, ['Grounded defensive guidance,', 'backed by verified citations.'], { size: 7.6, fill: C.muted, lh: 10 }));
  o.push(box(x + 44, y + 232, 176, 23, { fill: C.primary, rx: 11.5 }));
  o.push(t(x + 132, y + 247, 'Start Grounded Conversation', { size: 7.2, fill: C.bg, anchor: 'middle', weight: 700 }));

  // Daily tip
  o.push(box(x + 28, y + 272, 280, 90, { fill: C.panel, rx: 14 }));
  o.push(t(x + 44, y + 290, 'DAILY SECURITY TIP', { size: 6.6, fill: C.accent, weight: 700, ls: 0.8 }));
  o.push(
    lines(x + 44, y + 310, ['Turn on MFA wherever it is offered.', 'It blocks most account-takeover', 'attempts, even after a password leak.'], {
      size: 8,
      fill: C.text,
      lh: 12,
    })
  );

  // Topics
  o.push(t(x + 28, y + 384, 'Cybersecurity Topics', { size: 10, weight: 700 }));
  o.push(t(x + 308, y + 384, 'Explore all', { size: 7, fill: C.primary, anchor: 'end' }));
  const topics = [
    ['Phishing', '5 documents'],
    ['Passwords', '5 documents'],
    ['Ransomware', '4 documents'],
    ['Web security', '5 documents'],
  ];
  topics.forEach(([name, count], i) => {
    const cx = x + 28 + (i % 2) * 144;
    const cy = y + 396 + Math.floor(i / 2) * 54;
    o.push(box(cx, cy, 136, 46, { fill: C.panel, rx: 11 }));
    o.push(t(cx + 12, cy + 20, name, { size: 8.4, weight: 600 }));
    o.push(t(cx + 12, cy + 34, count, { size: 6.6, fill: C.muted }));
  });

  // Recent conversations
  o.push(t(x + 28, y + 522, 'Recent Conversations', { size: 10, weight: 700 }));
  o.push(t(x + 308, y + 522, 'View all', { size: 7, fill: C.primary, anchor: 'end' }));
  [
    ['Phishing basics', '2 messages · yesterday'],
    ['MFA and passkeys', '4 messages · 2 days ago'],
  ].forEach(([name, meta], i) => {
    const ry = y + 534 + i * 40;
    o.push(box(x + 28, ry, 280, 34, { fill: C.panel, rx: 9 }));
    o.push(t(x + 44, ry + 15, name, { size: 7.6, weight: 600 }));
    o.push(t(x + 44, ry + 27, meta, { size: 6.4, fill: C.muted }));
  });

  o.push(tabBar(x, y + 636, 'Home'));
  return o.join('');
}

function chatScreen(x, y) {
  const o = [];
  o.push(icon('shield', x + 32, y + 62, 9, C.primary));
  o.push(t(x + 48, y + 58, 'CyberGuard RAG', { size: 11.5, weight: 700 }));
  o.push(t(x + 48, y + 71, 'Grounded in CISA · NIST · OWASP', { size: 6.4, fill: C.muted }));
  o.push(t(x + 314, y + 62, '+ New', { size: 7.4, fill: C.primary, anchor: 'end', weight: 600 }));
  o.push(`<line x1="${x + 12}" y1="${y + 80}" x2="${x + 348}" y2="${y + 80}" stroke="${C.borderSoft}"/>`);

  const filters = [
    ['All Topics', 62, true],
    ['Phishing', 52, false],
    ['Auth & MFA', 62, false],
    ['Ransomware', 68, false],
  ];
  let fx = x + 24;
  filters.forEach(([label, w, on]) => {
    o.push(box(fx, y + 90, w, 20, { fill: on ? 'rgba(0,212,255,0.16)' : C.panel, stroke: on ? 'rgba(0,212,255,0.5)' : C.borderSoft, rx: 10 }));
    o.push(t(fx + w / 2, y + 103.5, label, { size: 6.8, fill: on ? C.primary : C.muted, anchor: 'middle', weight: 600 }));
    fx += w + 6;
  });

  // First exchange
  o.push(box(x + 118, y + 124, 190, 56, { fill: C.panel2, stroke: C.border, rx: 14 }));
  o.push(lines(x + 132, y + 146, ['How do I protect myself', 'against phishing?'], { size: 8.2, fill: C.text, lh: 13 }));

  o.push(`<circle cx="${x + 36}" cy="${y + 218}" r="11" fill="rgba(0,212,255,0.14)" stroke="rgba(0,212,255,0.4)"/>`);
  o.push(icon('shield', x + 36, y + 218, 6, C.primary, 1.2));
  o.push(box(x + 54, y + 200, 282, 176, { fill: C.panel, stroke: C.border, rx: 14 }));
  o.push(tag(x + 68, y + 212, 'GROUNDED', { size: 6.6, color: C.accent, bg: 'rgba(0,229,168,0.12)', h: 16 }));
  o.push(
    lines(
      x + 68,
      y + 242,
      ['Verify the sender and inspect links', 'before clicking. Report suspicious', 'messages to IT, then delete them.', 'Enable MFA on every account that', 'offers it.'],
      { size: 7.8, fill: C.text, lh: 12 }
    )
  );
  o.push(box(x + 68, y + 304, 108, 19, { fill: 'rgba(0,212,255,0.12)', stroke: 'rgba(0,212,255,0.4)', rx: 9 }));
  o.push(t(x + 122, y + 317, 'PHISH-001 · 74%', { size: 6.4, fill: C.primary, anchor: 'middle', family: MONO }));
  o.push(box(x + 182, y + 304, 104, 19, { fill: 'rgba(0,212,255,0.12)', stroke: 'rgba(0,212,255,0.4)', rx: 9 }));
  o.push(t(x + 234, y + 317, 'AUTH-003 · 68%', { size: 6.4, fill: C.primary, anchor: 'middle', family: MONO }));
  o.push(t(x + 68, y + 342, 'Helpful', { size: 6.8, fill: C.muted }));
  o.push(t(x + 108, y + 342, 'Not helpful', { size: 6.8, fill: C.muted2 }));

  // Second exchange (bounded history)
  o.push(box(x + 150, y + 392, 158, 34, { fill: C.panel2, stroke: C.border, rx: 12 }));
  o.push(t(x + 164, y + 413, 'What about SMS codes?', { size: 7.8, fill: C.text }));

  o.push(`<circle cx="${x + 36}" cy="${y + 464}" r="11" fill="rgba(0,212,255,0.14)" stroke="rgba(0,212,255,0.4)"/>`);
  o.push(icon('shield', x + 36, y + 464, 6, C.primary, 1.2));
  o.push(box(x + 54, y + 448, 282, 110, { fill: C.panel, stroke: C.border, rx: 14 }));
  o.push(tag(x + 68, y + 460, 'GROUNDED', { size: 6.6, color: C.accent, bg: 'rgba(0,229,168,0.12)', h: 16 }));
  o.push(lines(x + 68, y + 490, ['Prefer an authenticator app or a', 'passkey; SMS codes are weaker.'], { size: 7.8, fill: C.text, lh: 12 }));
  o.push(box(x + 68, y + 520, 96, 19, { fill: 'rgba(0,212,255,0.12)', stroke: 'rgba(0,212,255,0.4)', rx: 9 }));
  o.push(t(x + 116, y + 533, 'AUTH-003 · 81%', { size: 6.4, fill: C.primary, anchor: 'middle', family: MONO }));

  // Input
  o.push(box(x + 24, y + 584, 312, 34, { fill: C.panel2, stroke: C.border, rx: 17 }));
  o.push(t(x + 42, y + 605, 'Ask a cybersecurity question…', { size: 7.8, fill: C.muted2 }));
  o.push(`<circle cx="${x + 318}" cy="${y + 601}" r="12" fill="${C.primary}"/>`);
  o.push(t(x + 318, y + 605, '→', { size: 10, fill: C.bg, anchor: 'middle', weight: 700 }));

  o.push(tabBar(x, y + 636, 'Chat'));
  return o.join('');
}

function citationScreen(x, y) {
  const o = [];
  // Dimmed chat behind
  o.push(chatScreen(x, y));
  o.push(box(x + 11, y + 11, PW - 22, PH - 22, { fill: 'rgba(3,10,20,0.62)', rx: 29 }));

  // Sheet
  o.push(box(x + 11, y + 248, 338, 460, { fill: C.panel, stroke: C.border, rx: 24 }));
  o.push(box(x + 170, y + 262, 20, 3, { fill: C.muted2, rx: 1.5 }));
  o.push(tag(x + 36, y + 284, 'PHISH-001', { size: 7.6, color: C.primary, bg: 'rgba(0,212,255,0.12)', h: 18, bold: true }));
  o.push(t(x + 312, y + 300, '✕', { size: 11, fill: C.muted, anchor: 'middle' }));
  o.push(lines(x + 36, y + 330, ['Phishing Guidance: Stopping', 'the Attack Cycle at Phase One'], { size: 11, weight: 700, lh: 15 }));
  o.push(`<line x1="${x + 36}" y1="${y + 358}" x2="${x + 324}" y2="${y + 358}" stroke="${C.borderSoft}"/>`);

  o.push(t(x + 36, y + 380, 'Organization', { size: 6.6, fill: C.muted }));
  o.push(t(x + 36, y + 394, 'CISA, NSA, FBI, MS-ISAC', { size: 7.8, fill: C.text }));
  o.push(t(x + 210, y + 380, 'Location', { size: 6.6, fill: C.muted }));
  o.push(t(x + 210, y + 394, 'Page 6', { size: 7.8, fill: C.text }));

  o.push(t(x + 36, y + 422, 'Semantic Match', { size: 6.6, fill: C.muted }));
  o.push(t(x + 36, y + 437, '74% similarity', { size: 8.6, fill: C.accent, weight: 700 }));

  o.push(box(x + 36, y + 452, 288, 52, { fill: C.bg2, stroke: C.borderSoft, rx: 9 }));
  o.push(t(x + 48, y + 468, 'Official Reference URL', { size: 6.4, fill: C.muted }));
  o.push(t(x + 48, y + 482, 'https://www.cisa.gov/sites/default/', { size: 6.4, fill: C.text, family: MONO }));
  o.push(t(x + 48, y + 493, 'files/2023-10/Phishing-Guidance.pdf', { size: 6.4, fill: C.text, family: MONO }));

  o.push(box(x + 36, y + 520, 288, 34, { fill: C.primary, rx: 17 }));
  o.push(t(x + 180, y + 541, 'Open Official Source', { size: 8.6, fill: C.bg, anchor: 'middle', weight: 700 }));

  o.push(t(x + 180, y + 592, 'EN · PDF · published 2023', { size: 6.6, fill: C.muted2, anchor: 'middle' }));
  o.push(t(x + 180, y + 626, 'Citations come from ChromaDB metadata,', { size: 6.8, fill: C.muted, anchor: 'middle' }));
  o.push(t(x + 180, y + 637, 'never from the model output.', { size: 6.8, fill: C.muted, anchor: 'middle' }));

  return o.join('');
}

export function fig4() {
  const b = [];
  b.push(
    header(
      W,
      4,
      'Mobile client: grounded answers with visible sources',
      'React Native + Expo + strict TypeScript — the Home, Chat and citation-sheet screens from the shipped app.',
      'SecureStore · single-flight refresh · strict tsc',
      C.primary
    )
  );

  const xs = [190, 620, 1050];
  b.push(phoneFrame(xs[0], PY));
  b.push(homeScreen(xs[0], PY));
  b.push(phoneFrame(xs[1], PY));
  b.push(chatScreen(xs[1], PY));
  b.push(phoneFrame(xs[2], PY));
  b.push(citationScreen(xs[2], PY));

  const captions = ['Home · daily tip, topics, recent chats', 'Chat · grounded answer with source chips', 'Citation sheet · organisation, section, match'];
  captions.forEach((label, i) => {
    b.push(t(xs[i] + PW / 2, 930, label, { size: 11, fill: C.muted, anchor: 'middle' }));
  });

  b.push(t(W / 2, 966, 'UI rendered from the app\u2019s shipped component styles and copy.', { size: 9.5, fill: C.muted2, anchor: 'middle', italic: true }));

  return svgDoc(W, H, b.join('\n'));
}
