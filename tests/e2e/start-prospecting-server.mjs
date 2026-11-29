#!/usr/bin/env node

import { copyFileSync, mkdirSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';

const projectDirectory = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const configDirectory = path.join(process.cwd(), 'config');
mkdirSync(configDirectory, { recursive: true });
copyFileSync(
  path.join(projectDirectory, 'src/gameTest/resources/m16/precision-prospecting.toml'),
  path.join(configDirectory, 'precision-prospecting.toml')
);

const result = spawnSync('./run.sh', process.argv.slice(2), { stdio: 'inherit' });

if (result.error) {
  throw result.error;
}

process.exit(result.status ?? 1);
