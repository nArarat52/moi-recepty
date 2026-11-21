import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { height, palette, screens, typography, vector, width } from './screens.mjs';

const root = dirname(fileURLToPath(import.meta.url));
const icons = {};
const assets = new Set();
const ids = new Set(screens.map(({ id }) => id));
if (ids.size !== screens.length) throw Error('Duplicate screen IDs.');

function prepare(nodes, screen) {
  for (const node of nodes) {
    if (node.to && !ids.has(node.to)) throw Error(screen + ': missing screen ' + node.to);
    if (node.type === 'photo') assets.add(node.asset);
    if (node.type === 'icon') {
      icons[node.icon] ??= {};
      icons[node.icon][node.color] ??= {};
      icons[node.icon][node.color][node.filled ? 'filled' : 'line'] = vector(node.icon, palette[node.color], node.filled);
    }
    if (node.children) prepare(node.children, screen);
  }
}
for (const screen of screens) prepare(screen.nodes, screen.id);

const photos = Object.fromEntries(await Promise.all([...assets].map(async (name) => [
  name, (await readFile(join(root, 'assets', name + '.jpg'))).toString('base64'),
])));
const design = JSON.stringify({ width, height, palette, typography, screens, photos, icons });
const escaped = design.replaceAll('<', '\\u003c');
const figmaPath = join(root, 'figma');
await mkdir(figmaPath, { recursive: true });
await Promise.all([
  writeFile(join(figmaPath, 'manifest.json'), JSON.stringify({
    name: 'Мои рецепты — импорт полного дизайна',
    id: '1795257129846303793',
    api: '1.0.0',
    editorType: ['figma'],
    main: 'code.js',
    documentAccess: 'dynamic-page',
    networkAccess: { allowedDomains: ['none'] },
  }, null, 2) + '\n'),
  writeFile(join(figmaPath, 'code.js'), 'const DESIGN = ' + design + ';\n' + await readFile(join(root, 'figma-import.mjs'), 'utf8')),
  writeFile(join(root, 'preview.html'), (await readFile(join(root, 'preview-template.html'), 'utf8')).replace('<!-- DESIGN -->', () =>
    '<script>const DESIGN = ' + escaped + ';</script>')),
]);
console.log('Main screens:', screens.filter(({ state }) => !state).length);
console.log('States:', screens.filter(({ state }) => state).length);
console.log('Photographs:', assets.size);
