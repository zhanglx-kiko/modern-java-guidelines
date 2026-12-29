import assert from 'node:assert/strict';
import test from 'node:test';
import zlib from 'node:zlib';
import { MAX_ZIP_BYTES, readZipEntries } from './zip-entries.mjs';

function buildZip(entries) {
  const localEntries = [];
  const directoryEntries = [];
  let localOffset = 0;

  for (const [index, entry] of entries.entries()) {
    const name = Buffer.from(`entry-${index}.txt`, 'utf8');
    const compressed = zlib.deflateRawSync(entry.data);
    const declaredSize = entry.declaredUncompressedSize ?? entry.data.length;
    const declaredCrc32 = entry.declaredCrc32 ?? 0;
    const localHeader = Buffer.alloc(30);
    localHeader.writeUInt32LE(0x04034b50, 0);
    localHeader.writeUInt16LE(20, 4);
    localHeader.writeUInt16LE(8, 8);
    localHeader.writeUInt32LE(declaredCrc32, 14);
    localHeader.writeUInt32LE(compressed.length, 18);
    localHeader.writeUInt32LE(declaredSize, 22);
    localHeader.writeUInt16LE(name.length, 26);
    localEntries.push(localHeader, name, compressed);

    const centralDirectory = Buffer.alloc(46);
    centralDirectory.writeUInt32LE(0x02014b50, 0);
    centralDirectory.writeUInt16LE(20, 4);
    centralDirectory.writeUInt16LE(20, 6);
    centralDirectory.writeUInt16LE(8, 10);
    centralDirectory.writeUInt32LE(declaredCrc32, 16);
    centralDirectory.writeUInt32LE(compressed.length, 20);
    centralDirectory.writeUInt32LE(declaredSize, 24);
    centralDirectory.writeUInt16LE(name.length, 28);
    centralDirectory.writeUInt32LE(localOffset, 42);
    directoryEntries.push(centralDirectory, name);
    localOffset += localHeader.length + name.length + compressed.length;
  }

  const localData = Buffer.concat(localEntries);
  const centralDirectory = Buffer.concat(directoryEntries);
  const eocd = Buffer.alloc(22);
  eocd.writeUInt32LE(0x06054b50, 0);
  eocd.writeUInt16LE(entries.length, 8);
  eocd.writeUInt16LE(entries.length, 10);
  eocd.writeUInt32LE(centralDirectory.length, 12);
  eocd.writeUInt32LE(localData.length, 16);
  return Buffer.concat([localData, centralDirectory, eocd]);
}

test('reads a valid deflated ZIP entry', () => {
  const expected = Buffer.from('bounded zip parsing', 'utf8');
  const entries = readZipEntries(buildZip([{ data: expected, declaredCrc32: 0xc946bc87 }]));
  assert.equal(entries.length, 1);
  assert.equal(entries[0].name, 'entry-0.txt');
  assert.deepEqual(entries[0].data, expected);
});

test('rejects an entry whose declared CRC does not match its contents', () => {
  const invalidChecksum = buildZip([{ data: Buffer.from('checksum mismatch'), declaredCrc32: 0 }]);
  assert.throws(() => readZipEntries(invalidChecksum), /checksum.*does not match/);
});

test('rejects an entry whose actual expansion exceeds the inflater limit', () => {
  const compressedBomb = buildZip([{ data: Buffer.alloc(1024 * 1024 + 1, 0x41), declaredUncompressedSize: 1 }]);
  assert.throws(() => readZipEntries(compressedBomb), /exceeds the expansion limit/);
});

test('rejects an archive whose declared total expansion exceeds the archive limit', () => {
  const entries = Array.from({ length: 5 }, () => ({
    data: Buffer.alloc(1024 * 1024, 0x41),
    declaredCrc32: 0x81f6bec9
  }));
  assert.throws(() => readZipEntries(buildZip(entries)), /total expansion limit/);
});

test('rejects an entry whose declared size understates its actual expansion', () => {
  const mismatchedEntry = buildZip([{ data: Buffer.alloc(64, 0x41), declaredUncompressedSize: 1 }]);
  assert.throws(() => readZipEntries(mismatchedEntry), /expanded size.*does not match/);
});

test('rejects a ZIP buffer above the compressed size limit before parsing it', () => {
  assert.throws(() => readZipEntries(Buffer.alloc(MAX_ZIP_BYTES + 1)), /compressed size limit/);
});
