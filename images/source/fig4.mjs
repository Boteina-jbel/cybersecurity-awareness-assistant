// Figure 4 — the real Android screenshots from images/app screens/.
// Replaces the earlier synthetic UI rendering.
import fs from 'node:fs';
import path from 'node:path';
import { C, svgDocFlat, smallHeader, t } from './lib.mjs';

const here = path.dirname(new URL(import.meta.url).pathname).replace(/^\/([A-Za-z]:)/, '$1');
const shotsDir = path.resolve(here, '..', 'app screens');

const dataUri = (file) =>
  'data:image/jpeg;base64,' + fs.readFileSync(path.join(shotsDir, file)).toString('base64');

// Chosen from the capture set: dashboard, a grounded answer, and its citation sheet.
const SHOTS = [
  ['screen 6.jpeg', 'Home dashboard'],
  ['screen 9.jpeg', 'Grounded answer'],
  ['screen 10.jpeg', 'Citation sheet'],
];

const PHONE_W = 590;
const PHONE_H = 1280;

export function fig4() {
  const W = 960;
  const H = 760;
  const top = 126;
  const h = 582;
  const w = h * (PHONE_W / PHONE_H);
  const gap = 30;
  const x0 = (W - (w * SHOTS.length + gap * (SHOTS.length - 1))) / 2;

  const body = [];
  body.push(
    smallHeader(
      W,
      4,
      'The app, on a real device',
      'Android build: home dashboard, a grounded answer, and the citation sheet behind it.'
    )
  );

  SHOTS.forEach(([file, label], i) => {
    const x = x0 + i * (w + gap);
    body.push(`<defs><clipPath id="phone${i}"><rect x="${x}" y="${top}" width="${w}" height="${h}" rx="20"/></clipPath></defs>`);
    body.push(`<rect x="${x + 3}" y="${top + 6}" width="${w}" height="${h}" rx="20" fill="#02090F" opacity="0.6"/>`);
    body.push(
      `<image x="${x}" y="${top}" width="${w}" height="${h}" preserveAspectRatio="xMidYMid slice" clip-path="url(#phone${i})" href="${dataUri(file)}"/>`
    );
    body.push(`<rect x="${x}" y="${top}" width="${w}" height="${h}" rx="20" fill="none" stroke="${C.border}" stroke-width="1.4"/>`);
    body.push(
      t(x + w / 2, top + h + 27, label, {
        size: 12.5,
        fill: C.text,
        weight: 600,
        anchor: 'middle',
      })
    );
  });

  body.push(
    t(W / 2, 750, 'Captured from the installed build \u2014 retrieval, guardrails and citations are the app\u2019s own output.', {
      size: 10.5,
      fill: C.muted2,
      anchor: 'middle',
    })
  );

  return svgDocFlat(W, H, body.join('\n'));
}
