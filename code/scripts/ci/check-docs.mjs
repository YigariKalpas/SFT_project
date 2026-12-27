// 递点 · 文档内容完整性校验（I-63 的可执行实现：章节/编号/链接/图片/CN/CSV）
// 用法：node code/scripts/ci/check-docs.mjs [--root <repo>]
import fs from 'node:fs';
import path from 'node:path';
import { parseArgs, resolveRoot, readUtf8 } from './api-contract.mjs';

const args = parseArgs();
const root = resolveRoot(args.root);
const docsDir = path.join(root, 'docs');
const errors = [];
const notes = [];

const requiredDocs = [
  ['01', '需求规约', ['1 介绍', '2 整体描述', '3 需求调研', '5 主要的功能需求描述', '6 非功能需求描述']],
  ['02', '需求分析规约', ['1 引言', '2 功能需求', '3 非功能需求', '4 运行环境规定']],
  ['03', '概要设计规约', ['1 引言', '2 概要设计']],
  ['04', '详细设计规约', ['1 引言', '2 软件体系结构', '3 模块设计', '4 类设计', '5 实现细节补全']],
  ['05', '测试规约', ['1 范围与依据', '2 测试策略', '3 测试用例', '4 非功能测试', '5 缺陷记录与回归']],
  ['06', '实施计划与Issue分工', ['4 Issue 清单', '5 DDL', '8 远端仓库工程化']],
  ['07', 'I-00-环境构建与自查', ['1 环境基线', '7 自查要求']],
  ['08', '接口约束规约', ['7 接口清单', '8 幂等', '10 接口变更流程']],
  ['09', '界面设计规约', ['1 设计目标与原则', '4 页面设计', '5 状态、空态与错误处理映射']],
  ['10', '骨架进度与课程结构分析', ['1 度量口径', '4 风险与缓解']],
  ['11', '飞书启动说明简稿', ['1 群公告版', '4 附：规则速答']],
  ['12', '过程管理与质量控制', ['1 管理控制机制总览', '4 Gate 检查表', '7 度量指标']],
];

function findDoc(prefix, titlePart) {
  const names = fs.readdirSync(docsDir).filter((n) => n.startsWith(prefix) && n.endsWith('.md'));
  const expected = names[0] || '';
  if (!expected) {
    errors.push(`缺少必需文档：docs/${prefix}-*.md（${titlePart}）`);
    return null;
  }
  return path.join(docsDir, expected);
}

for (const [prefix, titlePart, sections] of requiredDocs) {
  const file = findDoc(prefix, titlePart);
  if (!file) continue;
  const text = readUtf8(file);
  if (!/^#\s+/m.test(text)) errors.push(`docs/${path.basename(file)} 缺少 H1 标题`);
  for (const sec of sections) {
    const has = text.split(/\r?\n/).some((line) => line.startsWith('## ') && line.includes(sec));
    if (!has) errors.push(`docs/${path.basename(file)} 缺少必需章节：${sec}`);
  }
}

// 关键口径必需词（CN-044 后的写作口径基线）。
const requiredTerms = new Map([
  ['01', ['M/L/F', '有效工作日']],
  ['02', ['M/L/F', '3/5/6/8/10', '有效日']],
  ['03', ['M/L/F', '3/5/6/8/10']],
  ['05', ['TC-U-01', 'TC-O-01', 'TC-W-01', 'TC-B-01']],
  ['08', ['28 组', '统一响应']],
  ['09', ['M/L/F', '3/5/6/8/10', '有效工作日']],
]);
for (const [prefix, terms] of requiredTerms) {
  const file = fs.readdirSync(docsDir).find((n) => n.startsWith(prefix) && n.endsWith('.md'));
  if (!file) continue;
  const text = readUtf8(path.join(docsDir, file));
  for (const term of terms) {
    if (!text.includes(term)) errors.push(`docs/${file} 缺少必需口径词：${term}`);
  }
}

// 已废词黑名单：保留历史/否定/废除说明，禁止把旧口径当现行口径使用。
const bannedTerms = ['楼层费', '工时', '系数', '抢单'];
const legacyContext = /不|无|替代|删除|历史|归档|范围外|不做|不用|废除|废弃|已废|不设|CN-|留空|裁剪|顺延|原|旧/;
for (const [prefix] of requiredDocs) {
  const file = fs.readdirSync(docsDir).find((n) => n.startsWith(prefix) && n.endsWith('.md'));
  if (!file) continue;
  const text = readUtf8(path.join(docsDir, file));
  text.split(/\r?\n/).forEach((line, i) => {
    for (const term of bannedTerms) {
      if (line.includes(term) && !legacyContext.test(line)) {
        errors.push(`docs/${file}:${i + 1} 疑似将已废词当现行口径：${term}`);
      }
    }
    if (/〔I\d+〕/.test(line)) errors.push(`docs/${file}:${i + 1} 含旧追溯标记〔I…〕`);
  });
}

// docs/06 §4 Issue 清单的 I-xx 编号唯一（与 issues.csv 双源核对）。
let issueTableIds = null;
const d06File = fs.readdirSync(docsDir).find((n) => n.startsWith('06-') && n.endsWith('.md'));
if (d06File) {
  const lines = readUtf8(path.join(docsDir, d06File)).split(/\r?\n/);
  const start = lines.findIndex((l) => /^## 4\s/.test(l));
  const end = lines.findIndex((l, i) => i > start && /^## 5\s/.test(l));
  if (start >= 0) {
    const ids = [];
    for (let i = start + 1; i < (end > start ? end : lines.length); i++) {
      const m = lines[i].match(/^\|\s*(I-\d+)\s*\|/);
      if (m) ids.push(m[1]);
    }
    const set = new Set(ids);
    for (const id of set) {
      if (ids.filter((x) => x === id).length > 1) errors.push(`docs/${d06File} §4 Issue 编号重复：${id}`);
    }
    if (set.size < 48) errors.push(`docs/${d06File} §4 Issue 编号少于 48：${set.size}`);
    issueTableIds = set;
    notes.push(`docs/${d06File} §4 Issue 编号=${set.size}`);
  }
}

function walkMarkdown(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const ent of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, ent.name);
    if (ent.isDirectory()) {
      if (ent.name === 'archive') continue;
      walkMarkdown(full, out);
    } else if (ent.isFile() && ent.name.endsWith('.md')) out.push(full);
  }
  return out;
}

const mdFiles = [path.join(root, 'README.md'), ...walkMarkdown(docsDir)]
  .filter((f) => fs.existsSync(f))
  .sort((a, b) => a.localeCompare(b));

function stripCodeBlocks(text) {
  return text
    .replace(/```[\s\S]*?```/g, '')
    .replace(/~~~[\s\S]*?~~~/g, '')
    .replace(/`[^`\n]*`/g, '');
}

function checkMarkdownLinks(file) {
  const text = stripCodeBlocks(readUtf8(file));
  const re = /!?\[[^\]]*\]\(([^)\n]+)\)/g;
  let m;
  while ((m = re.exec(text))) {
    let target = m[1].trim();
    if (!target) continue;
    if (target.startsWith('<')) {
      const end = target.indexOf('>');
      if (end > 0) target = target.slice(1, end);
    } else {
      target = target.split(/\s+/)[0];
    }
    if (!target || /^(?:https?:|mailto:|tel:|data:|#)/i.test(target)) continue;
    if (target.includes('{{') || target.includes('${')) continue;
    let clean = target.split('#')[0].split('?')[0];
    if (!clean) continue;
    try { clean = decodeURIComponent(clean); } catch { /* 保留原始路径 */ }
    if (clean.startsWith('/')) clean = clean.slice(1);
    const candidates = [
      path.resolve(path.dirname(file), clean),
      path.resolve(root, clean),
      path.resolve(root, 'docs', clean),
    ];
    if (!candidates.some((p) => fs.existsSync(p))) {
      const line = text.slice(0, m.index).split('\n').length;
      errors.push(`相对链接/图片不存在：${path.relative(root, file).replace(/\\/g, '/')}:${line} → ${target}`);
    }
  }
}
for (const file of mdFiles) checkMarkdownLinks(file);

// CN 唯一、按文档顺序递增（允许历史缺号，例如 CN-011 未使用，但禁止重复/倒序）。
const changelog = readUtf8(path.join(docsDir, 'CHANGELOG.md'));
const cnNums = [...changelog.matchAll(/^###\s+CN-(\d{3})\b/gm)].map((m) => Number(m[1]));
const cnSeen = new Set();
for (const n of cnNums) {
  if (cnSeen.has(n)) errors.push(`CHANGELOG 中 CN 编号重复：CN-${String(n).padStart(3, '0')}`);
  cnSeen.add(n);
}
for (let i = 1; i < cnNums.length; i++) {
  if (cnNums[i] <= cnNums[i - 1]) {
    errors.push(`CHANGELOG 中 CN 顺序异常：CN-${String(cnNums[i - 1]).padStart(3, '0')} 之后出现 CN-${String(cnNums[i]).padStart(3, '0')}`);
    break;
  }
}
if (!cnNums.length) errors.push('CHANGELOG 未找到 CN 变更单标题');

// TC 编号唯一覆盖 43 条（05 测试规约是当前基线）。
const testDoc = findDoc('05', '测试规约');
if (testDoc) {
  const tcIds = [...new Set([...readUtf8(testDoc).matchAll(/TC-[A-Z]-\d+/g)].map((m) => m[0]))];
  if (tcIds.length < 43) errors.push(`docs/05 中 TC 唯一编号少于 43：实际 ${tcIds.length}`);
  notes.push(`docs/05 TC 唯一编号=${tcIds.length}`);
}

// issues.csv：Issue ID 唯一、字段完整、至少 48 条。
const csvFile = path.join(docsDir, 'issues.csv');
if (!fs.existsSync(csvFile)) {
  errors.push('缺少 docs/issues.csv');
} else {
  const lines = readUtf8(csvFile).split(/\r?\n/).filter((l) => l.trim());
  const header = lines[0].split(',').map((h) => h.trim());
  const expected = ['id', 'title', 'labels', 'milestone', 'assignee', 'estimate_days', 'due', 'depends_on', 'acceptance'];
  if (!expected.every((h) => header.includes(h))) errors.push(`docs/issues.csv 表头缺少字段：${expected.filter((h) => !header.includes(h)).join('、')}`);
  const idIdx = header.indexOf('id');
  const seen = new Set();
  for (const line of lines.slice(1)) {
    const cols = line.split(',');
    const id = (cols[idIdx] || '').trim();
    if (!id) { errors.push('docs/issues.csv 存在空 Issue ID 行'); continue; }
    if (seen.has(id)) errors.push(`docs/issues.csv Issue ID 重复：${id}`);
    seen.add(id);
  }
  if (seen.size < 48) errors.push(`docs/issues.csv Issue 条目少于 48：实际 ${seen.size}`);
  notes.push(`docs/issues.csv Issue=${seen.size}`);
  if (issueTableIds) {
    for (const id of seen) if (!issueTableIds.has(id)) errors.push(`issues.csv Issue ${id} 不在 docs/06 §4 清单`);
    for (const id of issueTableIds) if (!seen.has(id)) errors.push(`docs/06 §4 Issue ${id} 不在 issues.csv`);
  }
}

console.log(`[docs] 必需文档 01–12 已检查；Markdown 链接扫描 ${mdFiles.length} 个文件；CN=${cnNums.length}；TC=${testDoc ? '已校验' : '缺失'}`);
for (const n of notes) console.log(`[docs] 提示：${n}`);

if (errors.length) {
  console.error(`\n[FAIL] 文档内容校验失败（${errors.length} 项）：`);
  for (const e of errors) console.error(`  - ${e}`);
  process.exit(1);
}
console.log('[OK] 文档章节、必需词/旧词、相对链接/图片、CN/TC/I 编号与 issues.csv 校验通过。');
