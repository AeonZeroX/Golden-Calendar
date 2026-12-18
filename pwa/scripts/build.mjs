#!/usr/bin/env node
import { cpSync, existsSync, mkdirSync, rmSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = dirname(fileURLToPath(import.meta.url));
const pwaRoot = resolve(__dirname, '..');
const outDir = resolve(pwaRoot, '..', 'docs', 'app');

rmSync(outDir, { recursive: true, force: true });
mkdirSync(outDir, { recursive: true });

for (const entry of ['index.html', 'styles.css', 'manifest.webmanifest', 'sw.js', 'src']) {
  const srcPath = resolve(pwaRoot, entry);
  if (!existsSync(srcPath)) {
    throw new Error(`Missing PWA asset: ${srcPath}`);
  }
  cpSync(srcPath, resolve(outDir, entry), { recursive: true });
}

console.log(`Built Golden Calendar PWA -> ${outDir}`);
