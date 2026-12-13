import fs from 'node:fs';
import path from 'node:path';
import { icon, markOnly, logo, logoCard, logoStacked, wordmarkOnly, social } from './brand.mjs';

const here = path.dirname(new URL(import.meta.url).pathname).replace(/^\/([A-Za-z]:)/, '$1');
const out = path.resolve(here, '..');

const files = [
  ['cyberguard-icon.svg', icon()],
  ['cyberguard-mark.svg', markOnly('dark')],
  ['cyberguard-mark-light.svg', markOnly('light')],
  ['cyberguard-logo.svg', logo('dark')],
  ['cyberguard-logo-light.svg', logo('light')],
  ['cyberguard-logo-card.svg', logoCard()],
  ['cyberguard-logo-stacked.svg', logoStacked('dark')],
  ['cyberguard-logo-stacked-light.svg', logoStacked('light')],
  ['cyberguard-wordmark.svg', wordmarkOnly('dark')],
  ['cyberguard-wordmark-light.svg', wordmarkOnly('light')],
  ['cyberguard-social-1280x640.svg', social()],
];

for (const [name, svg] of files) {
  fs.writeFileSync(path.join(out, name), svg, 'utf8');
  console.log('wrote', name, svg.length, 'bytes');
}
