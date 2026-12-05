import { readdir, readFile } from 'node:fs/promises';
import { spawnSync } from 'node:child_process';
import path from 'node:path';

// Syntax-check .cjs and .mjs source files
for (const directory of ['src', 'scripts']) {
    for (const name of await readdir(directory).catch(() => [])) {
        if (!/\.(cjs|mjs)$/.test(name)) continue;
        const file = path.join(directory, name);
        const source = await readFile(file, 'utf8');
        const result = spawnSync(process.execPath, ['--check', '--input-type', name.endsWith('.cjs') ? 'commonjs' : 'module', '-'], { input: source, encoding: 'utf8' });
        if (result.status !== 0) throw new Error(`${file}: ${result.stderr}`);
    }
}
console.log('All JavaScript source files parse cleanly.');
