#!/usr/bin/env node
/**
 * Build pre-populated `androidApp/src/main/assets/handadeul_content.db`
 * using ONLY Node.js built-in modules (`node:sqlite`, `fs`, `path`, `fetch`).
 *
 * Public-domain translations downloaded from `scrollmapper/bible_databases`
 * (cached locally in `.gitignore`d `local_bible_pack/cache/`):
 *   - ko_krv_old : KorRV    (개역한글 1961)
 *   - en_web     : WEB      (World English Bible)
 *   - en_kjv     : KJV      (King James Version 1769)
 *   - ja_kougo   : JpnKougo (口語訳 1955)
 *   - zh_cuv_t   : ChiUn    (和合本 繁體)
 *   - zh_cuv_s   : ChiUns   (和合本 简体)
 *
 * Optional private/custom packs placed in `local_bible_pack/custom/<translation_id>.json`
 * are also merged into the local DB without ever being committed to Git.
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { DatabaseSync } from 'node:sqlite';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');

const SCHEMA_PATH = path.join(
  ROOT,
  'shared/src/commonMain/sqldelight/content/com/tsungmn/handadeulbible/db/content/ContentSchema.sq',
);
const CACHE_DIR = path.join(ROOT, 'local_bible_pack/cache');
const CUSTOM_DIR = path.join(ROOT, 'local_bible_pack/custom');
const OUT_DIR = path.join(ROOT, 'androidApp/src/main/assets');
const OUT_DB = path.join(OUT_DIR, 'handadeul_content.db');
const OUT_VERSION = path.join(OUT_DIR, 'handadeul_content_version.txt');

const CONTENT_VERSION = '2026.12.31-pd2-slim';
const INCLUDE_ALL_SOURCES = process.argv.includes('--all');
const DEFAULT_BUNDLED_TRANSLATION_IDS = new Set(['ko_krv_old']);

const LANGUAGES = [
  ['ko', '한국어', 'HANGUL', 'CHOSEONG', 0, 'noto_serif_kr'],
  ['en', 'English', 'LATIN', 'ALPHABET', 0, 'noto_serif'],
  ['ja', '日本語', 'CJK', 'KANA', 0, 'noto_serif_jp'],
  ['zh-Hant', '繁體中文', 'HAN', 'PINYIN', 0, 'noto_serif_tc'],
  ['zh-Hans', '简体中文', 'HAN', 'PINYIN', 0, 'noto_serif_sc'],
  ['mn', 'Монгол хэл', 'CYRILLIC', 'ALPHABET', 0, 'noto_serif'],
];

const TRANSLATIONS = [
  ['ko_krv', 'ko', '개역개정', '개역', 'Sample seed', 1, 1],
  ['ko_krv_old', 'ko', '개역한글', '한글', 'Public Domain', 1, 1],
  ['ko_rnksv', 'ko', '새번역', '새번', 'Sample seed', 1, 1],
  ['en_web', 'en', 'World English Bible', 'WEB', 'Public Domain', 1, 1],
  ['en_kjv', 'en', 'King James Version', 'KJV', 'Public Domain', 1, 1],
  ['en_asv', 'en', 'American Standard Version', 'ASV', 'Public Domain', 0, 1],
  ['ja_kougo', 'ja', '口語訳', '口語', 'Public Domain', 1, 1],
  ['zh_cuv_t', 'zh-Hant', '和合本 (繁體)', '和繁', 'Public Domain', 1, 1],
  ['zh_cuv_s', 'zh-Hans', '和合本 (简体)', 'CUV', 'Public Domain', 1, 1],
  ['zh_cuv_p', 'zh-Hans', '和合本 (拼音)', 'CUV-P', 'Public Domain', 0, 1],
  ['mn_mbs', 'mn', 'Ариун Библи (MBS)', 'MBS', 'Sample seed', 1, 1],
  ['mn_2004', 'mn', 'Ариун Библи (2004)', '2004', 'Sample seed', 1, 1],
];

// Canonical 66 Protestant books: [bookId, testament, chapterCount]
const BOOKS = [
  [1, 'OT', 50], [2, 'OT', 40], [3, 'OT', 27], [4, 'OT', 36], [5, 'OT', 34],
  [6, 'OT', 24], [7, 'OT', 21], [8, 'OT', 4], [9, 'OT', 31], [10, 'OT', 24],
  [11, 'OT', 22], [12, 'OT', 25], [13, 'OT', 29], [14, 'OT', 36], [15, 'OT', 10],
  [16, 'OT', 13], [17, 'OT', 10], [18, 'OT', 42], [19, 'OT', 150], [20, 'OT', 31],
  [21, 'OT', 12], [22, 'OT', 8], [23, 'OT', 66], [24, 'OT', 52], [25, 'OT', 5],
  [26, 'OT', 48], [27, 'OT', 12], [28, 'OT', 14], [29, 'OT', 3], [30, 'OT', 9],
  [31, 'OT', 1], [32, 'OT', 4], [33, 'OT', 7], [34, 'OT', 3], [35, 'OT', 3],
  [36, 'OT', 3], [37, 'OT', 2], [38, 'OT', 14], [39, 'OT', 4],
  [40, 'NT', 28], [41, 'NT', 16], [42, 'NT', 24], [43, 'NT', 21], [44, 'NT', 28],
  [45, 'NT', 16], [46, 'NT', 16], [47, 'NT', 13], [48, 'NT', 6], [49, 'NT', 6],
  [50, 'NT', 4], [51, 'NT', 4], [52, 'NT', 5], [53, 'NT', 3], [54, 'NT', 6],
  [55, 'NT', 4], [56, 'NT', 3], [57, 'NT', 1], [58, 'NT', 13], [59, 'NT', 5],
  [60, 'NT', 5], [61, 'NT', 3], [62, 'NT', 5], [63, 'NT', 1], [64, 'NT', 1],
  [65, 'NT', 1], [66, 'NT', 22],
];

const SOURCES = [
  {
    translationId: 'ko_krv_old',
    label: '개역한글 (KorRV)',
    urls: [
      'https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/KorRV.json',
      'https://raw.githubusercontent.com/thiagobodruk/bible/master/json/ko_krv.json',
    ],
  },
  {
    translationId: 'en_web',
    label: 'World English Bible (WEB)',
    urls: [
      'https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_web.json',
    ],
  },
  {
    translationId: 'en_kjv',
    label: 'King James Version (KJV)',
    urls: [
      'https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/KJV.json',
      'https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_kjv.json',
    ],
  },
  {
    translationId: 'en_asv',
    label: 'American Standard Version (ASV)',
    urls: [
      'https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/ASV.json',
      'https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_asv.json',
    ],
  },
  {
    translationId: 'ja_kougo',
    label: '口語訳 (JapKougo)',
    urls: [
      'https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/JapKougo.json',
    ],
  },
  {
    translationId: 'zh_cuv_t',
    label: '和合本 繁體 (ChiUn)',
    urls: [
      'https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/ChiUn.json',
    ],
  },
  {
    translationId: 'zh_cuv_s',
    label: '和合本 简体 (CUNPSS)',
    urls: [
      'https://raw.githubusercontent.com/thiagobodruk/bible/master/json/zh_cunpss-shen.json',
    ],
  },
];

function extractDdlStatements(schemaSql) {
  const statements = [];
  const regex = /(CREATE\s+(?:TABLE|INDEX)\s+[\s\S]*?;)/gi;
  let match;
  while ((match = regex.exec(schemaSql)) !== null) {
    statements.push(match[1].trim());
  }
  return statements;
}

async function downloadWithCache(source) {
  fs.mkdirSync(CACHE_DIR, { recursive: true });
  const cacheFile = path.join(CACHE_DIR, `${source.translationId}.json`);
  if (fs.existsSync(cacheFile) && fs.statSync(cacheFile).size > 50_000) {
    console.log(`[cache] ${source.translationId} (${source.label})`);
    return fs.readFileSync(cacheFile, 'utf8').replace(/^\uFEFF/, '');
  }

  let lastErr = null;
  for (const url of source.urls) {
    try {
      console.log(`[fetch] ${source.translationId} <- ${url}`);
      const res = await fetch(url);
      if (!res.ok) {
        lastErr = new Error(`HTTP ${res.status} for ${url}`);
        console.warn(`  -> skipped (${res.status})`);
        continue;
      }
      const text = (await res.text()).replace(/^\uFEFF/, '');
      if (text.length < 50_000) {
        lastErr = new Error(`Response too small (${text.length} bytes) for ${url}`);
        continue;
      }
      fs.writeFileSync(cacheFile, text, 'utf8');
      return text;
    } catch (err) {
      lastErr = err;
      console.warn(`  -> error: ${err.message}`);
    }
  }
  throw new Error(`Failed to download ${source.translationId}: ${lastErr?.message ?? 'unknown error'}`);
}

/**
 * Normalizes punctuation and stray footnote spacing artifacts from public-domain JSON packs.
 */
function cleanVerseText(raw) {
  let text = String(raw ?? '')
    .replace(/^\uFEFF/, '')
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, '')
    .replace(/\s*"\s*\([^)]*\)\.?/g, '')
    .replace(/\s+([,.;:?!])/g, '$1')
    .replace(/"\s*([^"]+?)\s*"/g, (_, inner) => `"${inner.trim()}"`)
    .replace(/\s{2,}/g, ' ')
    .trim();
  return text;
}

/**
 * Normalizes multiple standard JSON Bible formats into `[bookId, chapter, verse, text][]`.
 */
function parseBibleJson(rawText) {
  const data = JSON.parse(rawText);
  const rows = [];

  // Format A: scrollmapper { books: [{ name, chapters: [{ chapter, verses: [{ verse, text }] }] }] }
  if (data && Array.isArray(data.books)) {
    data.books.forEach((book, bookIdx) => {
      const bookId = bookIdx + 1;
      if (bookId < 1 || bookId > 66) return;
      if (!Array.isArray(book.chapters)) return;
      book.chapters.forEach((ch, chIdx) => {
        const chapterNum = Number(ch.chapter ?? chIdx + 1);
        if (!Array.isArray(ch.verses)) return;
        ch.verses.forEach((v, vIdx) => {
          const verseNum = Number(v.verse ?? vIdx + 1);
          const text = cleanVerseText(v.text);
          if (chapterNum > 0 && verseNum > 0 && text.length > 0) {
            rows.push([bookId, chapterNum, verseNum, text]);
          }
        });
      });
    });
    return rows;
  }

  // Format B: thiagobodruk [{ abbrev, chapters: [["v1", "v2"], ...] }]
  if (Array.isArray(data) && data.length > 0 && Array.isArray(data[0]?.chapters)) {
    data.forEach((book, bookIdx) => {
      const bookId = bookIdx + 1;
      if (bookId < 1 || bookId > 66) return;
      book.chapters.forEach((verses, chIdx) => {
        const chapterNum = chIdx + 1;
        if (!Array.isArray(verses)) return;
        verses.forEach((rawVerse, vIdx) => {
          const verseNum = vIdx + 1;
          const text = cleanVerseText(rawVerse);
          if (text.length > 0) {
            rows.push([bookId, chapterNum, verseNum, text]);
          }
        });
      });
    });
    return rows;
  }

  // Format C: flat { verses: [{ book, chapter, verse, text }] }
  if (data && Array.isArray(data.verses)) {
    data.verses.forEach((v) => {
      const bookId = Number(v.book ?? v.book_id);
      const chapterNum = Number(v.chapter);
      const verseNum = Number(v.verse);
      const text = cleanVerseText(v.text);
      if (bookId >= 1 && bookId <= 66 && chapterNum > 0 && verseNum > 0 && text.length > 0) {
        rows.push([bookId, chapterNum, verseNum, text]);
      }
    });
    return rows;
  }

  throw new Error('Unrecognized Bible JSON format.');
}

async function main() {
  if (!fs.existsSync(SCHEMA_PATH)) {
    throw new Error(`Schema file not found: ${SCHEMA_PATH}`);
  }
  fs.mkdirSync(OUT_DIR, { recursive: true });

  const schemaSql = fs.readFileSync(SCHEMA_PATH, 'utf8');
  const ddlStatements = extractDdlStatements(schemaSql);
  if (ddlStatements.length === 0) {
    throw new Error('No CREATE TABLE / CREATE INDEX statements found in ContentSchema.sq');
  }

  const tempDb = `${OUT_DB}.tmp`;
  if (fs.existsSync(tempDb)) fs.unlinkSync(tempDb);

  const db = new DatabaseSync(tempDb);
  db.exec('PRAGMA journal_mode = DELETE;');
  db.exec('PRAGMA synchronous = OFF;');
  db.exec('PRAGMA foreign_keys = ON;');

  for (const stmt of ddlStatements) {
    db.exec(stmt);
  }
  db.exec('PRAGMA user_version = 1;');

  const insertLang = db.prepare(
    'INSERT OR REPLACE INTO languages(code, native_name, script_type, sort_strategy, is_rtl, default_font_key) VALUES (?, ?, ?, ?, ?, ?)',
  );
  const insertTranslation = db.prepare(
    'INSERT OR REPLACE INTO translations(id, language_code, name, abbreviation, copyright_notice, is_bundled, pack_version, downloaded_at) VALUES (?, ?, ?, ?, ?, 0, ?, NULL)',
  );
  const markBundled = db.prepare(
    'UPDATE translations SET is_bundled = 1 WHERE id = ?',
  );
  const insertBook = db.prepare(
    'INSERT OR REPLACE INTO books(book_id, testament, chapter_count) VALUES (?, ?, ?)',
  );
  const insertVerse = db.prepare(
    'INSERT OR REPLACE INTO verses(translation_id, book_id, chapter, verse, text) VALUES (?, ?, ?, ?, ?)',
  );
  const insertMeta = db.prepare(
    'INSERT OR REPLACE INTO content_meta(key, value) VALUES (?, ?)',
  );

  db.exec('BEGIN TRANSACTION;');
  for (const row of LANGUAGES) insertLang.run(...row);
  for (const [id, lang, name, abbr, notice, , packVersion] of TRANSLATIONS) {
    insertTranslation.run(id, lang, name, abbr, notice, packVersion);
  }
  for (const row of BOOKS) insertBook.run(...row);
  db.exec('COMMIT;');

  const selectedSources = INCLUDE_ALL_SOURCES
    ? SOURCES
    : SOURCES.filter((s) => DEFAULT_BUNDLED_TRANSLATION_IDS.has(s.translationId));
  const bundledIds = new Set();

  let totalVerses = 0;
  const summary = [];

  for (const source of selectedSources) {
    const raw = await downloadWithCache(source);
    const verses = parseBibleJson(raw);
    db.exec('BEGIN TRANSACTION;');
    for (const [bookId, chapter, verse, text] of verses) {
      insertVerse.run(source.translationId, bookId, chapter, verse, text);
    }
    markBundled.run(source.translationId);
    db.exec('COMMIT;');
    bundledIds.add(source.translationId);
    totalVerses += verses.length;
    summary.push({ id: source.translationId, label: source.label, verses: verses.length });
    console.log(`[loaded] ${source.translationId}: ${verses.length.toLocaleString()} verses`);
  }

  // Optional local/private translations in `local_bible_pack/custom/<translation_id>.json`
  if (fs.existsSync(CUSTOM_DIR)) {
    const knownIds = new Set(TRANSLATIONS.map((t) => t[0]));
    for (const entry of fs.readdirSync(CUSTOM_DIR)) {
      if (!entry.endsWith('.json')) continue;
      const translationId = path.basename(entry, '.json');
      if (!knownIds.has(translationId)) {
        console.warn(`[skip custom] Unknown translation_id '${translationId}' in ${entry}`);
        continue;
      }
      const raw = fs.readFileSync(path.join(CUSTOM_DIR, entry), 'utf8').replace(/^\uFEFF/, '');
      const verses = parseBibleJson(raw);
      db.exec('BEGIN TRANSACTION;');
      for (const [bookId, chapter, verse, text] of verses) {
        insertVerse.run(translationId, bookId, chapter, verse, text);
      }
      markBundled.run(translationId);
      db.exec('COMMIT;');
      bundledIds.add(translationId);
      totalVerses += verses.length;
      summary.push({ id: translationId, label: `${translationId} (custom)`, verses: verses.length });
      console.log(`[loaded custom] ${translationId}: ${verses.length.toLocaleString()} verses`);
    }
  }

  insertMeta.run('bundled_content_version', CONTENT_VERSION);
  db.exec('ANALYZE;');
  db.exec('VACUUM;');
  db.close();

  if (fs.existsSync(OUT_DB)) fs.unlinkSync(OUT_DB);
  fs.renameSync(tempDb, OUT_DB);
  fs.writeFileSync(OUT_VERSION, `${CONTENT_VERSION}\n`, 'utf8');

  const sizeMb = (fs.statSync(OUT_DB).size / (1024 * 1024)).toFixed(2);
  console.log(`\n=== Bundled Content DB Summary (${INCLUDE_ALL_SOURCES ? 'FULL --all' : 'SLIM default'}) ===`);
  for (const item of summary) {
    console.log(`  - ${item.id.padEnd(12)} ${String(item.verses).padStart(6)} verses  (${item.label})`);
  }
  console.log(`Bundled IDs  : ${Array.from(bundledIds).join(', ')}`);
  console.log(`Total verses : ${totalVerses.toLocaleString()}`);
  console.log(`Output DB    : ${OUT_DB} (${sizeMb} MB)`);
  console.log(`Version file : ${OUT_VERSION} (${CONTENT_VERSION})`);
}

main().catch((err) => {
  console.error('\n[build_content_db] FAILED:', err.message);
  process.exit(1);
});
