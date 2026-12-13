import { C, svgDoc, box, t, header } from './lib.mjs';

const W = 1600;
const H = 900;
const BASE = 700;
const TOP = 250;
const SCALE = BASE - TOP;

const y = (v) => BASE - v * SCALE;

const SERIES = [
  { name: 'Context precision', short: 'CP', mean: 0.5016, median: 0.3917, min: 0, max: 1, cx: 310, kind: 'r' },
  { name: 'Context recall', short: 'CR', mean: 0.7051, median: 0.775, min: 0, max: 1, cx: 470, kind: 'r' },
  { name: 'Faithfulness', short: 'FA', mean: 0.9418, median: 1, min: 0.2857, max: 1, cx: 740, kind: 'g' },
  { name: 'Response relevancy', short: 'RR', mean: 0.9395, median: 0.9513, min: 0.8603, max: 0.991, cx: 900, kind: 'g' },
];

function barPath(x, top, w, r = 8) {
  return `M${x} ${BASE} V${top + r} Q${x} ${top} ${x + r} ${top} H${x + w - r} Q${x + w} ${top} ${x + w} ${top + r} V${BASE} Z`;
}

export function fig5() {
  const b = [];
  b.push(
    header(
      W,
      5,
      'RAGAS baseline: generation is strong, retrieval is the weak link',
      'Means over the 30 answerable cases. Bars show the mean with min\u2013max range and median; 36 cases were run in total.',
      'RAGAS 0.4.4 · baseline · 2026-12-11',
      C.accent
    )
  );

  // Axes
  [0, 0.25, 0.5, 0.75, 1].forEach((v) => {
    const gy = y(v);
    b.push(`<line x1="160" y1="${gy}" x2="1040" y2="${gy}" stroke="${v === 0 ? C.border : C.borderSoft}" stroke-width="${v === 0 ? 1.3 : 1}"/>`);
    b.push(t(146, gy + 4, v.toFixed(2), { size: 10, fill: C.muted, anchor: 'end' }));
  });
  b.push(t(160, 228, 'score', { size: 9, fill: C.muted2 }));

  // Group labels
  b.push(t(390, 204, 'RETRIEVER', { size: 9.5, fill: C.primary, anchor: 'middle', weight: 700, ls: 1.8 }));
  b.push(t(820, 204, 'GENERATOR', { size: 9.5, fill: C.accent, anchor: 'middle', weight: 700, ls: 1.8 }));
  b.push(`<line x1="250" y1="216" x2="530" y2="216" stroke="rgba(0,212,255,0.45)" stroke-width="1.2"/>`);
  b.push(`<line x1="680" y1="216" x2="960" y2="216" stroke="rgba(0,229,168,0.45)" stroke-width="1.2"/>`);

  // Whiskers (behind bars)
  SERIES.forEach((s) => {
    const x = s.cx;
    b.push(`<line x1="${x}" y1="${y(s.min)}" x2="${x}" y2="${y(s.max)}" stroke="${C.muted}" stroke-width="1.3" opacity="0.8"/>`);
    [s.min, s.max].forEach((v) => {
      b.push(`<line x1="${x - 6}" y1="${y(v)}" x2="${x + 6}" y2="${y(v)}" stroke="${C.muted}" stroke-width="1.3" opacity="0.8"/>`);
    });
  });

  // Bars
  SERIES.forEach((s) => {
    const w = 120;
    const x = s.cx - w / 2;
    const top = y(s.mean);
    b.push(`<path d="${barPath(x, top, w)}" fill="url(#${s.kind === 'r' ? 'barRetrieval' : 'barGeneration'})" stroke="${s.kind === 'r' ? 'rgba(0,212,255,0.5)' : 'rgba(0,229,168,0.5)'}" stroke-width="1"/>`);
    b.push(t(s.cx, top - 32, s.mean.toFixed(2), { size: 22, fill: C.text, anchor: 'middle', weight: 700 }));
    // median tick
    b.push(`<rect x="${s.cx - 9}" y="${y(s.median) - 1}" width="18" height="2.6" rx="1.3" fill="${C.white}" opacity="0.9"/>`);
    b.push(t(s.cx, 730, s.name, { size: 10.5, fill: C.muted, anchor: 'middle' }));
  });

  // Legend
  b.push(`<rect x="160" y="758" width="18" height="10" rx="3" fill="url(#barRetrieval)"/>`);
  b.push(t(184, 767, 'Retrieval metrics', { size: 9.4, fill: C.muted }));
  b.push(`<rect x="330" y="758" width="18" height="10" rx="3" fill="url(#barGeneration)"/>`);
  b.push(t(354, 767, 'Generation metrics', { size: 9.4, fill: C.muted }));
  b.push(`<line x1="540" y1="763" x2="566" y2="763" stroke="${C.muted}" stroke-width="1.4"/><line x1="547" y1="758" x2="547" y2="768" stroke="${C.muted}" stroke-width="1.4"/><line x1="559" y1="758" x2="559" y2="768" stroke="${C.muted}" stroke-width="1.4"/>`);
  b.push(t(574, 767, 'min\u2013max', { size: 9.4, fill: C.muted }));
  b.push(`<rect x="680" y="761.5" width="16" height="2.6" rx="1.3" fill="${C.white}" opacity="0.9"/>`);
  b.push(t(704, 767, 'median', { size: 9.4, fill: C.muted }));

  // Right-hand run facts
  const stats = [
    ['36 / 36', 'backend calls succeeded', C.accent],
    ['30 / 30', 'answerable cases scored', C.primary],
    ['91.7%', 'expected status match', C.warning],
    ['100%', 'expected source in top-5', C.accent],
    ['2.31 s', 'average RAG latency', C.primary],
  ];
  stats.forEach(([value, label, color], i) => {
    const cy = 250 + i * 90;
    b.push(box(1100, cy, 420, 78, { fill: C.panel, rx: 13 }));
    b.push(t(1124, cy + 38, value, { size: 23, weight: 700, fill: color }));
    b.push(t(1124, cy + 58, label, { size: 9.4, fill: C.muted }));
  });

  // Callout + footnote
  b.push(box(60, 786, 1480, 76, { fill: 'rgba(245,158,11,0.06)', stroke: 'rgba(245,158,11,0.35)', rx: 13 }));
  b.push(t(84, 814, '3 of 6 guardrail cases returned GROUNDED instead of INSUFFICIENT_CONTEXT (CYBER-33, 34, 35).', { size: 10, weight: 600, fill: C.warning }));
  b.push(t(84, 836, 'Similarity is not sufficiency: reranking and a second-stage relevance check are the next experiments.', { size: 9.4, fill: C.muted }));
  b.push(t(60, 884, 'RAGAS 0.4.4 · judge gemini-3.5-flash-lite · 31 documents / 1,958 chunks · scores are diagnostic signals, not proof of correctness.', { size: 8.6, fill: C.muted2, italic: true }));

  return svgDoc(W, H, b.join('\n'));
}
