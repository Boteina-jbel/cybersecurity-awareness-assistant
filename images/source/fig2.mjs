import { C, svgDoc, box, t, lines, arrow, tag, header, icon, wrap } from './lib.mjs';

const W = 1600;
const H = 1040;

const STEPS = [
  ['POST /api/v1/chat/ask', 'JWT · rate limit 25/min · DTO validation · conversation ownership'],
  ['PromptGuardService', 'Offensive or malicious intent is refused before any retrieval', 'REFUSED_SAFETY'],
  ['QueryContextualizer', 'Follow-ups are rewritten from the last six messages into a standalone query'],
  ['Query embedding', 'gemini-embedding-001 · 768 dimensions · multilingual EN / FR'],
  ['ChromaDB retrieval', 'Cosine similarity · topK = 5 · threshold 0.55 · optional category filter', 'INSUFFICIENT_CONTEXT'],
  ['PromptBuilder', 'System guardrails plus XML-isolated, sanitised <retrieved_context>'],
  ['Gemini generation', 'gemini-3.5-flash-lite · low temperature · answers restricted to the context'],
  ['CitationExtractor', 'Dedupe and sort verified citations built from ChromaDB metadata'],
  ['Persist and respond', 'messages + message_citations → ChatResponse (status = GROUNDED)'],
];

const NOTES = [
  ['shield', C.danger, 'Safety gate', 'PromptGuard refuses offensive intent before retrieval. The guard runs before embedding, so no quota is spent on a request it will reject.'],
  ['warn', C.warning, 'Fail closed', 'Similarity is not sufficiency. If no chunk clears 0.55, the answer is INSUFFICIENT_CONTEXT with zero citations — never an improvisation.'],
  ['lock', C.primary, 'Prompt isolation', 'Retrieved text is wrapped in <retrieved_context> and tag breakouts are sanitised. Context is data, never instructions.'],
  ['check', C.accent, 'Citations from metadata', 'Codes, titles, organisations, URLs, sections and scores come from ChromaDB metadata, then dedupe and sort. The model never supplies a URL.'],
  ['chat', C.purple, 'Bounded history', 'The last six messages are rewritten into a standalone query. History stays bounded, so prompts and cost stay predictable.'],
];

export function fig2() {
  const b = [];
  b.push(
    header(
      W,
      2,
      'The RAG request lifecycle: three gates before an answer',
      'RagService.answerQuestion(...) is a straight line with explicit exits — safety, sufficiency and citation integrity are enforced in code.',
      '9 steps · 3 exits · 0 invented citations',
      C.accent
    )
  );

  // Main column
  STEPS.forEach(([title, sub, badge], i) => {
    const y = 180 + i * 86;
    b.push(box(120, y, 780, 68, { fill: C.panel, stroke: C.border, rx: 14 }));
    b.push(`<circle cx="154" cy="${y + 34}" r="15" fill="rgba(0,212,255,0.1)" stroke="rgba(0,212,255,0.45)"/>`);
    b.push(t(154, y + 38.5, String(i + 1), { size: 12, fill: C.primary, weight: 700, anchor: 'middle' }));
    b.push(t(182, y + 30, title, { size: 13, weight: 700, family: title.includes('/api/') ? 'Cascadia Mono, Consolas, monospace' : undefined }));
    b.push(t(182, y + 50, sub, { size: 10, fill: C.muted }));
    if (badge) {
      const danger = badge === 'REFUSED_SAFETY';
      b.push(
        tag(884, y + 12, badge, {
          size: 8.4,
          color: danger ? C.danger : C.warning,
          bg: danger ? 'rgba(255,92,119,0.12)' : 'rgba(245,158,11,0.12)',
          h: 20,
          anchor: 'end',
        })
      );
    }
    if (i < STEPS.length - 1) b.push(arrow(510, y + 68, 510, y + 86));
  });

  // Notes column
  NOTES.forEach(([ic, color, title, body], i) => {
    const y = 180 + i * 138;
    b.push(box(960, y, 580, 122, { fill: C.panel, rx: 14 }));
    b.push(icon(ic, 990, y + 36, 12, color));
    b.push(t(1016, y + 32, title, { size: 12, weight: 700 }));
    b.push(
      lines(1016, y + 55, wrap(body, 82).slice(0, 3), {
        size: 9.7,
        fill: C.muted,
        lh: 17,
      })
    );
  });

  // Status legend
  b.push(box(960, 870, 580, 92, { fill: C.panel2, rx: 14 }));
  b.push(t(984, 894, 'RETURNED STATUS', { size: 9, fill: C.muted, weight: 700, ls: 1.6 }));
  const rows = [
    [C.accent, 'GROUNDED — answer plus verified citations'],
    [C.warning, 'INSUFFICIENT_CONTEXT — no chunk above threshold'],
    [C.danger, 'REFUSED_SAFETY — defensive refusal, no retrieval'],
  ];
  rows.forEach(([color, label], i) => {
    b.push(`<circle cx="988" cy="${916 + i * 18}" r="3.4" fill="${color}"/>`);
    b.push(t(1000, 920 + i * 18, label, { size: 9.6, fill: C.text }));
  });

  return svgDoc(W, H, b.join('\n'));
}
