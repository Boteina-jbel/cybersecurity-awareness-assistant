import { C, MONO, svgDocFlat, box, t, lines, arrow, tag, smallHeader, icon } from './lib.mjs';

const W = 960;
const H = 700;

export function fig1() {
  const b = [];
  b.push(
    smallHeader(W, 1, 'One backend owns the RAG path', 'The client calls /api/v1 only. PostgreSQL is the record; ChromaDB is a rebuildable index.')
  );

  // ---------- Mobile ----------
  b.push(box(32, 124, 180, 420));
  b.push(t(48, 146, 'MOBILE', { size: 10, fill: C.primary, weight: 700, ls: 1.6 }));
  b.push(t(48, 168, 'React Native', { size: 14, weight: 700 }));
  b.push(t(48, 184, 'Expo · TypeScript', { size: 10.5, fill: C.muted }));

  const mcards = [
    [196, 88, 'Screens', ['Home · Chat', 'Knowledge · History']],
    [296, 92, 'Axios + JWT', ['single-flight refresh', 'Bearer on every call']],
    [400, 88, 'SecureStore', ['access + refresh', 'OS keychain']],
  ];
  mcards.forEach(([y, h, title, sub]) => {
    b.push(box(48, y, 148, h, { fill: C.panel2, rx: 11 }));
    b.push(t(62, y + 20, title, { size: 12.5, weight: 700 }));
    b.push(lines(62, y + 38, sub, { size: 11, fill: C.muted, lh: 16 }));
  });
  b.push(t(48, 512, 'No direct Gemini', { size: 10.5, fill: C.warning, weight: 600 }));
  b.push(t(48, 526, 'or ChromaDB access', { size: 10.5, fill: C.warning, weight: 600 }));

  // ---------- Backend ----------
  b.push(box(244, 124, 408, 460));
  b.push(t(260, 146, 'SPRING BOOT', { size: 10, fill: C.primary, weight: 700, ls: 1.6 }));
  b.push(t(260, 168, 'Java 21 · Spring 3.5', { size: 14, weight: 700 }));
  b.push(t(260, 184, '/api/v1 · JWT · RBAC', { size: 10, fill: C.muted, family: MONO }));

  b.push(box(260, 196, 376, 60, { fill: C.panel2, rx: 11 }));
  b.push(t(278, 218, 'ChatController → orchestration', { size: 12.5, weight: 700 }));
  b.push(t(278, 236, 'history · persistence · ChatResponse', { size: 11, fill: C.muted }));

  b.push(box(260, 272, 376, 212, { fill: 'rgba(0,229,168,0.05)', stroke: 'rgba(0,229,168,0.5)', rx: 12 }));
  b.push(t(278, 292, 'RAG CORE', { size: 10, fill: C.accent, weight: 700, ls: 1.6 }));
  const chips = [
    ['PromptGuard', 'safety gate'],
    ['Retrieve', 'top-5 · \u2265 0.55'],
    ['PromptBuilder', 'XML context'],
    ['Citations', 'from metadata'],
  ];
  chips.forEach(([title, sub], i) => {
    const cx = 276 + (i % 2) * 180;
    const cy = 304 + Math.floor(i / 2) * 72;
    b.push(box(cx, cy, 172, 64, { fill: C.panel, stroke: C.border, rx: 10 }));
    b.push(t(cx + 14, cy + 24, title, { size: 12.5, weight: 700 }));
    b.push(t(cx + 14, cy + 42, sub, { size: 10, fill: C.muted }));
    b.push(`<circle cx="${cx + 158}" cy="${cy + 16}" r="9" fill="rgba(0,212,255,0.12)"/>`);
    b.push(t(cx + 158, cy + 19.5, String(i + 1), { size: 8.5, fill: C.primary, anchor: 'middle', weight: 700 }));
  });
  b.push(t(278, 458, 'No qualifying chunk → INSUFFICIENT_CONTEXT', { size: 10.5, fill: C.text }));
  b.push(t(278, 474, 'Citations are never written by the model.', { size: 10.5, fill: C.muted }));

  b.push(box(260, 502, 376, 62, { fill: C.panel2, rx: 11 }));
  b.push(t(278, 524, 'Ingestion · async', { size: 12.5, weight: 700 }));
  b.push(t(278, 542, '6 loaders · 600/100 chunks · 1,958 vectors', { size: 11, fill: C.muted }));

  // ---------- Right column ----------
  b.push(box(684, 124, 244, 150));
  b.push(t(700, 144, 'GOOGLE GEMINI', { size: 10, fill: C.primary, weight: 700, ls: 1.4 }));
  b.push(t(700, 168, 'gemini-3.5-flash-lite', { size: 10.5, fill: C.primary, family: MONO }));
  b.push(t(700, 182, 'answer generation', { size: 10, fill: C.muted }));
  b.push(t(700, 206, 'gemini-embedding-001', { size: 10.5, fill: C.primary, family: MONO }));
  b.push(t(700, 220, '768-d · EN / FR', { size: 10, fill: C.muted }));
  b.push(t(700, 248, 'Model names live in config.', { size: 9.5, fill: C.muted, italic: true }));

  b.push(box(684, 290, 244, 116));
  b.push(t(700, 314, 'PostgreSQL 16', { size: 14, weight: 700 }));
  b.push(t(700, 332, 'system of record', { size: 10, fill: C.accent }));
  b.push(lines(700, 354, ['users · documents · jobs', 'messages · citations'], { size: 11, fill: C.muted, lh: 16 }));

  b.push(box(684, 422, 244, 162));
  b.push(t(700, 446, 'ChromaDB', { size: 14, weight: 700 }));
  b.push(t(700, 464, 'rebuildable index', { size: 10, fill: C.primary }));
  b.push(lines(700, 486, ['1,958 chunks · 768-d', 'cosine similarity search', 'deleting updates both'], { size: 11, fill: C.muted, lh: 16 }));

  // ---------- Connectors ----------
  b.push(arrow(212, 340, 244, 340));
  b.push(arrow(652, 198, 684, 198));
  b.push(arrow(652, 348, 684, 348, { both: true }));
  b.push(arrow(652, 470, 684, 470, { both: true }));

  // ---------- Footer ----------
  b.push(box(32, 604, 896, 64, { fill: C.panel, rx: 12 }));
  b.push(t(52, 630, 'Docker Compose: cyber-postgres · cyber-chroma · cyber-backend', { size: 12, weight: 600 }));
  b.push(t(52, 650, 'Keys, retrieval and safety logic stay server-side.', { size: 11, fill: C.muted }));

  return svgDocFlat(W, H, b.join('\n'));
}
