import zlib from 'node:zlib';

export const MAX_ZIP_BYTES = 2 * 1024 * 1024;
const MAX_ZIP_ENTRIES = 16;
const MAX_ENTRY_UNCOMPRESSED_BYTES = 1024 * 1024;
const MAX_TOTAL_UNCOMPRESSED_BYTES = 4 * 1024 * 1024;
const EOCD_MIN_BYTES = 22;
const EOCD_MAX_COMMENT_BYTES = 65_535;
const CRC32_TABLE = new Uint32Array(256);

for (let value = 0; value < CRC32_TABLE.length; value++) {
  let crc = value;
  for (let bit = 0; bit < 8; bit++) {
    crc = (crc & 1) !== 0 ? 0xedb88320 ^ (crc >>> 1) : crc >>> 1;
  }
  CRC32_TABLE[value] = crc >>> 0;
}

function calculateCrc32(data) {
  let crc = 0xffffffff;
  for (const byte of data) {
    crc = CRC32_TABLE[(crc ^ byte) & 0xff] ^ (crc >>> 8);
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function readZipEntryName(buffer, start, length) {
  return buffer.subarray(start, start + length).toString('utf8');
}

function inflateEntry(compressed, index) {
  try {
    return zlib.inflateRawSync(compressed, { maxOutputLength: MAX_ENTRY_UNCOMPRESSED_BYTES });
  } catch (error) {
    if (error?.code === 'ERR_BUFFER_TOO_LARGE') {
      throw new Error(`ZIP entry #${index} exceeds the expansion limit`);
    }
    throw new Error(`ZIP entry #${index} has invalid compressed data`);
  }
}

export function readZipEntries(zipBuffer) {
  if (!Buffer.isBuffer(zipBuffer)) throw new Error('ZIP input must be a Buffer');
  if (zipBuffer.length > MAX_ZIP_BYTES) throw new Error('ZIP archive exceeds the compressed size limit');
  if (zipBuffer.length < EOCD_MIN_BYTES) throw new Error('Invalid ZIP: EOCD not found');

  const firstEocdOffset = Math.max(0, zipBuffer.length - EOCD_MIN_BYTES - EOCD_MAX_COMMENT_BYTES);
  let eocdOffset = -1;
  for (let offset = zipBuffer.length - EOCD_MIN_BYTES; offset >= firstEocdOffset; offset--) {
    if (zipBuffer.readUInt32LE(offset) === 0x06054b50) {
      eocdOffset = offset;
      break;
    }
  }
  if (eocdOffset === -1) throw new Error('Invalid ZIP: EOCD not found');

  const diskNumber = zipBuffer.readUInt16LE(eocdOffset + 4);
  const directoryDisk = zipBuffer.readUInt16LE(eocdOffset + 6);
  const entriesOnDisk = zipBuffer.readUInt16LE(eocdOffset + 8);
  const totalEntries = zipBuffer.readUInt16LE(eocdOffset + 10);
  const centralDirectorySize = zipBuffer.readUInt32LE(eocdOffset + 12);
  const centralDirectoryOffset = zipBuffer.readUInt32LE(eocdOffset + 16);
  const commentLength = zipBuffer.readUInt16LE(eocdOffset + 20);
  const centralDirectoryEnd = centralDirectoryOffset + centralDirectorySize;

  if (diskNumber !== 0 || directoryDisk !== 0 || entriesOnDisk !== totalEntries) {
    throw new Error('Invalid ZIP: multi-disk archives are not supported');
  }
  if (totalEntries === 0xffff || centralDirectorySize === 0xffffffff || centralDirectoryOffset === 0xffffffff) {
    throw new Error('Invalid ZIP: ZIP64 archives are not supported');
  }
  if (totalEntries > MAX_ZIP_ENTRIES) throw new Error('ZIP archive exceeds the entry count limit');
  if (eocdOffset + EOCD_MIN_BYTES + commentLength !== zipBuffer.length) {
    throw new Error('Invalid ZIP: EOCD comment length mismatch');
  }
  if (centralDirectoryEnd !== eocdOffset || centralDirectoryEnd > zipBuffer.length) {
    throw new Error('Invalid ZIP: central directory bounds mismatch');
  }

  const entries = [];
  let pointer = centralDirectoryOffset;
  let totalUncompressedBytes = 0;
  let actualTotalUncompressedBytes = 0;
  for (let index = 0; index < totalEntries; index++) {
    if (pointer + 46 > centralDirectoryEnd || zipBuffer.readUInt32LE(pointer) !== 0x02014b50) {
      throw new Error(`Invalid ZIP: central directory entry #${index} is malformed`);
    }

    const flags = zipBuffer.readUInt16LE(pointer + 8);
    const method = zipBuffer.readUInt16LE(pointer + 10);
    const expectedCrc32 = zipBuffer.readUInt32LE(pointer + 16);
    const compressedSize = zipBuffer.readUInt32LE(pointer + 20);
    const uncompressedSize = zipBuffer.readUInt32LE(pointer + 24);
    const nameLength = zipBuffer.readUInt16LE(pointer + 28);
    const extraLength = zipBuffer.readUInt16LE(pointer + 30);
    const entryCommentLength = zipBuffer.readUInt16LE(pointer + 32);
    const localHeaderOffset = zipBuffer.readUInt32LE(pointer + 42);
    const entryEnd = pointer + 46 + nameLength + extraLength + entryCommentLength;
    if (entryEnd > centralDirectoryEnd) throw new Error(`Invalid ZIP: central directory entry #${index} is truncated`);
    if ((flags & 0x0001) !== 0) throw new Error(`Invalid ZIP: encrypted entry #${index} is not supported`);
    if (method !== 0 && method !== 8) throw new Error(`Invalid ZIP: compression method for entry #${index} is unsupported`);
    if (compressedSize > MAX_ZIP_BYTES || uncompressedSize > MAX_ENTRY_UNCOMPRESSED_BYTES) {
      throw new Error(`ZIP entry #${index} exceeds the size limit`);
    }
    totalUncompressedBytes += uncompressedSize;
    if (totalUncompressedBytes > MAX_TOTAL_UNCOMPRESSED_BYTES) {
      throw new Error('ZIP archive exceeds the total expansion limit');
    }

    const name = readZipEntryName(zipBuffer, pointer + 46, nameLength);
    if (localHeaderOffset + 30 > centralDirectoryOffset ||
        zipBuffer.readUInt32LE(localHeaderOffset) !== 0x04034b50) {
      throw new Error(`Invalid ZIP: local header for entry #${index} is malformed`);
    }
    const localFlags = zipBuffer.readUInt16LE(localHeaderOffset + 6);
    const localMethod = zipBuffer.readUInt16LE(localHeaderOffset + 8);
    const localCrc32 = zipBuffer.readUInt32LE(localHeaderOffset + 14);
    const localNameLength = zipBuffer.readUInt16LE(localHeaderOffset + 26);
    const localExtraLength = zipBuffer.readUInt16LE(localHeaderOffset + 28);
    const dataStart = localHeaderOffset + 30 + localNameLength + localExtraLength;
    const dataEnd = dataStart + compressedSize;
    if (localFlags !== flags || localMethod !== method ||
        ((flags & 0x0008) === 0 && localCrc32 !== expectedCrc32) ||
        readZipEntryName(zipBuffer, localHeaderOffset + 30, localNameLength) !== name ||
        dataStart > centralDirectoryOffset || dataEnd > centralDirectoryOffset) {
      throw new Error(`Invalid ZIP: local header for entry #${index} does not match`);
    }

    const compressed = zipBuffer.subarray(dataStart, dataEnd);
    const data = method === 0 ? compressed : inflateEntry(compressed, index);
    if (data.length !== uncompressedSize || (method === 0 && compressedSize !== uncompressedSize)) {
      throw new Error(`Invalid ZIP: expanded size for entry #${index} does not match`);
    }
    if (calculateCrc32(data) !== expectedCrc32) {
      throw new Error(`Invalid ZIP: checksum for entry #${index} does not match`);
    }
    actualTotalUncompressedBytes += data.length;
    if (actualTotalUncompressedBytes > MAX_TOTAL_UNCOMPRESSED_BYTES) {
      throw new Error('ZIP archive exceeds the total expansion limit');
    }
    entries.push({ name, data });
    pointer = entryEnd;
  }
  if (pointer !== centralDirectoryEnd) throw new Error('Invalid ZIP: central directory has trailing data');
  return entries;
}
