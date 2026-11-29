#!/usr/bin/env node

import { copyFileSync, mkdirSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';

const projectDirectory = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const arguments_ = process.argv.slice(2);

if (arguments_[0] === 'client' && arguments_[1] === 'launch') {
  const clientName = arguments_[2];
  const configDirectory = path.join(process.env.MCT_HOME, 'clients', clientName, 'minecraft', 'config');
  mkdirSync(configDirectory, { recursive: true });
  copyFileSync(
    path.join(projectDirectory, 'src/gameTest/resources/m16/precision-prospecting.toml'),
    path.join(configDirectory, 'precision-prospecting.toml')
  );
}

const result = spawnSync(
  path.join(path.dirname(process.env.MCT_HOME), 'pilot', 'node_modules', '.bin', 'mct'),
  arguments_,
  { stdio: 'inherit' }
);

if (result.error) {
  throw result.error;
}

process.exit(result.status ?? 1);
