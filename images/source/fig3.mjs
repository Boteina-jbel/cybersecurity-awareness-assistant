import { C, FONT, MONO, svgDoc, box, t, lines, arrow, tag, header } from './lib.mjs';

const W = 1600;
const H = 900;
const COLS = [
  { x: 60, w: 300, n: '01', name: 'READ & VERIFY', sub: 'manifest and integrity' },
  { x: 404, w: 300, n: '02', name: 'PARSE', sub: 'one loader per format' },
  { x: 748, w: 300, n: '03', name: 'PREPARE', sub: 'normalise and chunk' },
  { x: 1092, w: 448, n: '04', name: 'INDEX', sub: 'embed and persist' },
];

function card(x, y, w, h, title, subLines = [], opts = {}) {
  const out = [box(x, y, w, h, { fill: C.panel, rx: 13 })];
  out.push(t(x + 18, y + 26, title, { size: 11.2, weight: 700 }));
  if (subLines.length) {
    out.push(
      lines(x + 18, y + 46, subLines, {
        size: opts.size ?? 9.2,
        fill: opts.fill ?? C.muted,
        lh: opts.lh ?? 16,
        family: opts.family,
      })
    );
  }
  return out.join('');
}

export function fig3() {
  const b = [];
  b.push(
    header(
      W,
      3,
      'Ingestion: six native formats, one chunk contract',
      'A manifest-driven, format-aware pipeline turns 31 verified documents into 1,958 searchable chunks — idempotently.',
      '31 documents · 20.84 MB · 0 duplicates',
      C.primary
    )
  );

  COLS.forEach((c) => {
    b.push(t(c.x, 184, c.n, { size: 10, fill: C.primary, weight: 700, family: MONO }));
    b.push(t(c.x + 28, 184, c.name, { size: 10, fill: C.text, weight: 700, ls: 1.6 }));
    b.push(t(c.x, 203, c.sub, { size: 9, fill: C.muted }));
  });

  // ---- Column 1: read & verify ----
  b.push(card(60, 228, 300, 96, 'Trigger'));
  b.push(t(78, 278, '/api/v1/admin/documents/ingest', { size: 7.8, fill: C.primary, family: MONO }));
  b.push(t(78, 300, 'or a single uploaded file', { size: 9.2, fill: C.muted }));

  b.push(card(60, 338, 300, 162, 'Corpus manifest', ['31 documents · 20.84 MB']));
  const fmts = [
    ['PDF', '10'],
    ['HTML', '11'],
    ['MD', '6'],
    ['TXT', '2'],
    ['JSON', '1'],
    ['CSV', '1'],
  ];
  fmts.forEach(([fmt, n], i) => {
    const cx = 78 + (i % 3) * 88;
    const cy = 392 + Math.floor(i / 3) * 26;
    b.push(box(cx, cy, 82, 22, { fill: C.panel2, stroke: C.borderSoft, rx: 7 }));
    b.push(t(cx + 10, cy + 15, fmt, { size: 8.2, fill: C.text, family: MONO }));
    b.push(t(cx + 72, cy + 15, n, { size: 8.2, fill: C.primary, anchor: 'end', weight: 700 }));
  });
  b.push(t(78, 470, 'EN 26 · FR 5 · native formats', { size: 8.8, fill: C.muted }));
  b.push(t(78, 488, 'CISA 8 · NIST 7 · OWASP 7', { size: 8.8, fill: C.muted }));

  b.push(card(60, 514, 300, 108, 'SHA-256 checksum', ['integrity verified · 0 corrupted']));
  b.push(t(78, 582, 'idempotency key: hash + model', { size: 9, fill: C.warning }));
  b.push(tag(78, 592, 'unchanged file → skip', { size: 8, h: 18, color: C.warning, bg: 'rgba(245,158,11,0.1)' }));

  // ---- Column 2: parse ----
  b.push(card(404, 228, 300, 104, 'DocumentLoaderRegistry', ['routes by extension and type', 'emits segments, not whole files']));
  b.push(card(404, 346, 300, 176, 'Six native loaders'));
  const loaders = ['Pdf', 'Html', 'Markdown', 'TxtRfc', 'JsonKev', 'CsvAsvs'];
  loaders.forEach((name, i) => {
    const lx = 422 + (i % 2) * 136;
    const ly = 388 + Math.floor(i / 2) * 28;
    b.push(box(lx, ly, 128, 24, { fill: C.panel2, stroke: C.borderSoft, rx: 7 }));
    b.push(t(lx + 10, ly + 16, name, { size: 9, fill: C.text, family: MONO }));
  });
  b.push(t(422, 490, 'no artificial PDF conversion step', { size: 8.8, fill: C.accent }));
  b.push(t(422, 508, 'page or section survives extraction', { size: 8.8, fill: C.muted }));

  b.push(card(404, 536, 300, 86, 'ExtractedSegment', ['text + page / section label', 'boilerplate dropped by loader']));

  // ---- Column 3: prepare ----
  b.push(card(748, 228, 300, 96, 'TextNormalizer', ['whitespace · control characters', 'rejects non-substantive fragments']));
  b.push(card(748, 338, 300, 170, 'Configurable chunker', ['600 tokens · 100 overlap']));
  [0, 1, 2].forEach((i) => {
    const bx = 766 + i * 72;
    b.push(box(bx, 396, 118, 20, { fill: i === 0 ? 'rgba(0,212,255,0.28)' : 'rgba(0,212,255,0.16)', stroke: 'rgba(0,212,255,0.45)', rx: 6 }));
  });
  b.push(t(766, 440, '≈ 450 words per chunk', { size: 8.8, fill: C.muted }));
  b.push(t(766, 458, '≈ 75 words of overlap', { size: 8.8, fill: C.muted }));
  b.push(tag(766, 470, 'deterministic chunk ids', { size: 8, h: 18, color: C.primary, bg: 'rgba(0,212,255,0.1)' }));

  b.push(card(748, 522, 300, 100, 'Chunk contract'));
  b.push(
    lines(
      766,
      564,
      ['documentCode · title · organization', 'originalUrl · category · language', 'format · publicationDate · pageOrSection', 'sha256'],
      { size: 8.2, fill: C.muted, lh: 15, family: MONO }
    )
  );

  // ---- Column 4: index ----
  b.push(card(1092, 228, 448, 146, 'Embeddings'));
  b.push(t(1110, 296, 'gemini-embedding-001 · 768 dims', { size: 9.2, fill: C.primary, family: MONO }));
  b.push(lines(1110, 316, ['batches of 20 · 500 ms pause', '6 retries · exponential backoff to 60 s'], { size: 9.2, fill: C.muted, lh: 16 }));
  b.push(tag(1110, 344, 'quota-safe batching', { size: 8, h: 18, color: C.accent, bg: 'rgba(0,229,168,0.1)' }));
  for (let gy = 0; gy < 4; gy += 1) {
    for (let gx = 0; gx < 5; gx += 1) {
      b.push(`<circle cx="${1424 + gx * 16}" cy="${258 + gy * 16}" r="${gx === 2 && gy === 1 ? 3.2 : 2}" fill="${C.accent}" opacity="${gx === 2 && gy === 1 ? 0.95 : 0.4}"/>`);
    }
  }

  b.push(card(1092, 388, 448, 110, 'ChromaDB upsert', ['1,958 chunks · cosine index', 'metadata filters preserved for retrieval']));
  b.push(card(1092, 512, 448, 110, 'PostgreSQL audit', ['documents · ingestion_jobs', 'status INDEXED · chunkCount · model']));
  b.push(tag(1110, 596, 'idempotent re-run', { size: 8, h: 18, color: C.primary, bg: 'rgba(0,212,255,0.1)' }));

  // ---- Connectors ----
  b.push(arrow(360, 430, 404, 430));
  b.push(t(382, 421, 'route', { size: 8.2, fill: C.muted, anchor: 'middle' }));
  b.push(arrow(704, 430, 748, 430));
  b.push(t(726, 421, 'chunk', { size: 8.2, fill: C.muted, anchor: 'middle' }));
  b.push(arrow(1048, 430, 1092, 430));
  b.push(t(1070, 421, 'index', { size: 8.2, fill: C.muted, anchor: 'middle' }));

  // ---- Bottom: idempotency + stats ----
  b.push(box(60, 654, 1480, 100, { fill: C.panel, rx: 14 }));
  b.push(t(84, 682, 'Idempotency and recovery', { size: 11.5, weight: 700 }));
  b.push(t(84, 704, 'Same SHA-256 + embedding model → skip; a changed file deletes its old chunks and is re-indexed. Batches of 20 keep provider quotas happy.', { size: 9.5, fill: C.muted }));
  b.push(t(84, 722, 'Ingestion runs asynchronously; jobs interrupted by a restart are marked FAILED on startup and can be re-run safely.', { size: 9.5, fill: C.muted }));
  b.push(tag(1376, 672, 'async worker · startup-safe', { size: 8.4, h: 20, color: C.accent, bg: 'rgba(0,229,168,0.1)' }));

  const stats = [
    ['31', 'verified documents'],
    ['1,958', 'chunks in ChromaDB'],
    ['768', 'dimensions per vector'],
    ['0', 'duplicates / corrupted files'],
  ];
  stats.forEach(([value, label], i) => {
    const x = 60 + i * 375;
    b.push(box(x, 776, 355, 68, { fill: C.panel2, rx: 12 }));
    b.push(t(x + 20, 812, value, { size: 23, weight: 700, fill: i === 3 ? C.accent : C.primary }));
    b.push(t(x + 20, 830, label, { size: 9, fill: C.muted }));
  });

  return svgDoc(W, H, b.join('\n'));
}
