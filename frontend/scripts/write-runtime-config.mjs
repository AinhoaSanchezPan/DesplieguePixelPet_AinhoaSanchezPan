import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = dirname(fileURLToPath(import.meta.url));
const outputPath = resolve(__dirname, '../public/pixelpet-config.js');
const apiUrl = (process.env.PIXELPET_API_URL ?? '').trim().replace(/\/$/, '');

if (process.env.VERCEL && !apiUrl) {
  throw new Error('Falta PIXELPET_API_URL. Configura la URL del backend de Railway terminada en /api en Vercel.');
}

mkdirSync(dirname(outputPath), { recursive: true });
writeFileSync(
  outputPath,
  `window.__PIXELPET_CONFIG__ = {\n  apiUrl: ${JSON.stringify(apiUrl)}\n};\n`,
);
