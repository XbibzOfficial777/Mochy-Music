const test = require('node:test');
const assert = require('node:assert/strict');

// Inline pure functions (kept in sync with renderer/utils.ts and renderer/hooks/usePlayback.ts)

function nextIndex(index, length, direction, repeat, shuffle, random = Math.random) {
    if (!length) return -1;
    if (shuffle && direction > 0 && length > 1) {
        const next = (index + 1 + Math.floor(random() * (length - 1))) % length;
        return next === index ? ((index + 1) % length) : next;
    }
    const next = index + direction;
    if (next >= 0 && next < length) return next;
    return repeat === 'all' ? (next + length) % length : -1;
}

function normalizeSuggestions(values = [], limit = 8) {
    const seen = new Set();
    const result = [];
    for (const v of values) {
        if (typeof v !== 'string') continue;
        const text = v.replace(/\s+/g, ' ').trim();
        if (!text || seen.has(text.toLowerCase())) continue;
        seen.add(text.toLowerCase());
        result.push(text);
        if (result.length === limit) break;
    }
    return result;
}

function parseLyrics(text = '') {
    const lines = [];
    for (const line of text.split('\n')) {
        const stamps = [...line.matchAll(/\[(\d+):(\d+(?:\.\d+)?)\]/g)];
        const words = line.replace(/\[[^\]]*\]/g, '').trim();
        for (const stamp of stamps) lines.push({ time: Number(stamp[1]) * 60 + Number(stamp[2]), text: words });
    }
    return lines.sort((a, b) => a.time - b.time);
}

test('queue boundaries respect repeat and avoid repeating the current shuffled item', () => {
    assert.equal(nextIndex(0, 0, 1, 'off', false), -1);
    assert.equal(nextIndex(2, 3, 1, 'off', false), -1);
    assert.equal(nextIndex(2, 3, 1, 'all', false), 0);
    assert.equal(nextIndex(0, 3, -1, 'all', false), 2);
    assert.equal(nextIndex(0, 3, -1, 'off', false), -1);
    for (let index = 0; index < 5; index++) {
        for (const random of [0, .2, .5, .9999]) {
            const next = nextIndex(index, 5, 1, 'off', true, () => random);
            assert.notEqual(next, index);
            assert.ok(next >= 0 && next < 5);
        }
    }
});

test('search suggestions are trimmed, deduplicated and bounded', () => {
    assert.deepEqual(normalizeSuggestions(['  Lagu  pertama ', 'lagu pertama', '', 5, 'Lagu kedua'], 2), ['Lagu pertama', 'Lagu kedua']);
    assert.deepEqual(normalizeSuggestions([null, '   ']), []);
});

test('synced lyrics retain repeated timestamps and sort chronologically', () => {
    assert.deepEqual(parseLyrics('[ar:Artist]\n[00:12.50][01:12.5]Chorus\n[00:02]Intro\n[00:05.125]'), [
        { time: 2, text: 'Intro' }, { time: 5.125, text: '' }, { time: 12.5, text: 'Chorus' }, { time: 72.5, text: 'Chorus' },
    ]);
    assert.deepEqual(parseLyrics('plain lyrics'), []);
});
