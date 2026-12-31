// 递点 · 仓库格式与结构校验
// 校验：行尾空白、混合换行、PowerShell UTF-8 BOM、JSON 可解析、XML/SLNX 良构。
// 不改写文件；默认扫描 git 跟踪与未忽略的新文件，便于提交前自检。
// 用法：node code/scripts/ci/check-format.mjs [--root <repo>]
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { parseArgs, resolveRoot } from './api-contract.mjs';

const args = parseArgs();
const root = resolveRoot(args.root);
const errors = [];
const skipBinaryExt = new Set([
  '.png', '.jpg', '.jpeg', '.gif', '.webp', '.ico', '.pdf', '.docx', '.zip',
  '.jar', '.class', '.woff', '.woff2', '.ttf', '.eot', '.mp4', '.mov',
]);

function listFiles() {
  try {
    const out = execFileSync('git', ['-C', root, 'ls-files', '-z', '--cached', '--others', '--exclude-standard'], {
      encoding: 'buffer',
      stdio: ['ignore', 'pipe', 'ignore'],
    });
    return out.toString('utf8').split('\0').filter(Boolean).map((p) => p.replace(/\\/g, '/'));
  } catch {
    const out = [];
    const walk = (dir, rel = '') => {
      for (const ent of fs.readdirSync(dir, { withFileTypes: true })) {
        if (['.git', 'node_modules', 'target', 'dist', '.vs', '.review', '_extract'].includes(ent.name)) continue;
        const r = rel ? `${rel}/${ent.name}` : ent.name;
        if (ent.isDirectory()) walk(path.join(dir, ent.name), r);
        else out.push(r);
      }
    };
    walk(root);
    return out;
  }
}

function checkXml(text) {
  const cleaned = text
    .replace(/<\?[\s\S]*?\?>/g, '')
    .replace(/<!--[\s\S]*?-->/g, '')
    .replace(/<!DOCTYPE[^>]*>/g, '');
  const re = /<(\/?)([A-Za-z_][\w:.-]*)([^<>]*?)(\/?)>/g;
  const stack = [];
  let m;
  while ((m = re.exec(cleaned))) {
    const [, closing, name, , selfClosing] = m;
    if (selfClosing === '/') continue;
    if (closing === '/') {
      if (stack.pop() !== name) throw new Error(`XML 标签不匹配：</${name}>`);
    } else {
      stack.push(name);
    }
  }
  if (stack.length) throw new Error(`XML 标签未闭合：<${stack[stack.length - 1]}>`);
}

const files = listFiles();
let checked = 0;
for (const rel of files) {
  const base = path.basename(rel);
  const ext = path.extname(base).toLowerCase();
  if (skipBinaryExt.has(ext)) continue;
  if (rel.startsWith('docs/archive/')) continue;
  if (rel.startsWith('demo/')) continue;
  const full = path.join(root, rel);
  if (!fs.existsSync(full) || !fs.statSync(full).isFile()) continue;
  const buf = fs.readFileSync(full);
  if (buf.includes(0)) continue;
  let text;
  try {
    text = new TextDecoder('utf-8', { fatal: true }).decode(buf);
  } catch {
    errors.push(`${rel}: 不是合法 UTF-8`);
    continue;
  }
  checked++;

  if (ext === '.ps1') {
    const hasBom = buf.length >= 3 && buf[0] === 0xef && buf[1] === 0xbb && buf[2] === 0xbf;
    if (!hasBom) errors.push(`${rel}: .ps1 缺少 UTF-8 BOM`);
  }

  if ((text.match(/\r\n/g) || []).length > 0 && (text.match(/(?<!\r)\n/g) || []).length > 0) {
    errors.push(`${rel}: 混用 CRLF/LF 换行`);
  }

  // Markdown 行尾两个空格是合法的硬换行；行尾空白改由 CI 的 git diff --check 针对改动检查。
  if (ext !== '.md') {
    const lines = text.replace(/^\uFEFF/, '').split(/\r?\n/);
    const badLines = [];
    lines.forEach((line, i) => {
      if (/[ \t]+$/.test(line)) badLines.push(i + 1);
    });
    if (badLines.length) {
      errors.push(`${rel}: 行尾空白（${badLines.slice(0, 5).join(', ')}${badLines.length > 5 ? ' …' : ''}）`);
    }
  }

  const raw = text.replace(/^\uFEFF/, '');
  if (ext === '.json') {
    try { JSON.parse(raw); } catch (e) { errors.push(`${rel}: JSON 解析失败（${e.message}）`); }
  }
  if (ext === '.slnx' || ext === '.xml') {
    try { checkXml(raw); } catch (e) { errors.push(`${rel}: XML 良构检查失败（${e.message}）`); }
  }
}

console.log(`[format] 扫描文件=${files.length}，文本文件=${checked}；检查项：行尾空白/混合换行/PS1 BOM/JSON/XML`);
if (errors.length) {
  console.error(`\n[FAIL] 格式校验失败（${errors.length} 项）：`);
  for (const e of errors.slice(0, 100)) console.error(`  - ${e}`);
  if (errors.length > 100) console.error(`  ... 其余 ${errors.length - 100} 项`);
  process.exit(1);
}
console.log('[OK] 格式校验通过。');
