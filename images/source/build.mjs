import fs from 'node:fs';
import path from 'node:path';
import { fig1 } from './fig1.mjs';
import { fig2 } from './fig2.mjs';
import { fig3 } from './fig3.mjs';
import { fig4 } from './fig4.mjs';
import { fig5 } from './fig5.mjs';
import { coverWide, coverDevto } from './cover.mjs';

const here = path.dirname(new URL(import.meta.url).pathname).replace(/^\/([A-Za-z]:)/, '$1');

const files = [
  ['figure-1-system-architecture.svg', fig1()],
  ['figure-2-rag-workflow.svg', fig2()],
  ['figure-3-ingestion-pipeline.svg', fig3()],
  ['figure-4-mobile-screens.svg', fig4()],
  ['figure-5-ragas-results.svg', fig5()],
  ['cover-image.svg', coverWide()],
  ['cover-image-devto.svg', coverDevto()],
];

for (const [name, svg] of files) {
  fs.writeFileSync(path.join(here, name), svg, 'utf8');
  console.log('wrote', name, svg.length, 'bytes');
}
