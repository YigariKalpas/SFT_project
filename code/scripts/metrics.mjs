// 递点 · 过程度量脚本（I-65）
// 统计 Issue 状态/按人分布、TODO(I-xx)、自动化测试数、TC 覆盖、周工作量，并生成 Markdown 度量片段。
// 用法：node code/scripts/metrics.mjs [--write] [--root <repo>]
// 默认只输出片段；--write 会回填 docs/STATUS.md 的 <!-- METRICS:START --> ... <!-- METRICS:END --> 段。
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { parseArgs, resolveRoot, readUtf8 } from './ci/api-contract.mjs';

const args = parseArgs();
const root = resolveRoot(args.root);
const writeStatus = process.argv.includes('--write');

function parseCsv(text) {
  const rows = [];
  let row = [], field = '', inQuotes = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (inQuotes) {
      if (c === '"') {
        if (text[i + 1] === '"') { field += '"'; i++; } else inQuotes = false;
      } else field += c;
    } else if (c === '"') inQuotes = true;
    else if (c === ',') { row.push(field); field = ''; }
    else if (c === '\n' || c === '\r') {
      if (c === '\r' && text[i + 1] === '\n') i++;
      row.push(field); field = '';
      if (row.some((x) => x !== '')) rows.push(row);
      row = [];
    } else field += c;
  }
  if (field !== '' || row.length) { row.push(field); if (row.some((x) => x !== '')) rows.push(row); }
  if (rows.length && rows[0][0]) rows[0][0] = rows[0][0].replace(/^\uFEFF/, '');
  return rows;
}

function walk(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const ent of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, ent.name);
    if (ent.isDirectory()) walk(full, out);
    else if (ent.isFile()) out.push(full);
  }
  return out;
}

// 1) Issue 状态：CSV 提供主责/预估/截止，dashboard 快照提供实时 state/labels。
const csvRows = parseCsv(readUtf8(path.join(root, 'docs', 'issues.csv')));
const header = csvRows[0].map((h) => h.trim());
const rawIssues = csvRows.slice(1).map((cells) => {
  const o = {};
  header.forEach((h, i) => { o[h] = (cells[i] ?? '').trim(); });
  return o;
});
const dashFile = path.join(root, 'docs', 'dashboard', 'data.json');
let dashboard = null;
try { if (fs.existsSync(dashFile)) dashboard = JSON.parse(readUtf8(dashFile)); } catch { /* 使用 CSV 兜底 */ }
const dashById = new Map((dashboard?.issues || []).map((i) => [i.id, i]));

const issues = rawIssues.map((r) => {
  const d = dashById.get(r.id);
  const labels = d?.labels?.length ? d.labels : String(r.labels || '').split(',').map((s) => s.trim()).filter(Boolean);
  return {
    id: r.id,
    assignee: d?.assigneeCode || r.assignee || '未分配',
    estimateDays: Number(r.estimate_days) || 0,
    due: r.due || '',
    state: d?.state || 'open',
    labels,
    statusLabel: (labels.find((l) => l.startsWith('状态：')) || '').slice(3),
    blocked: labels.includes('blocked'),
  };
});

const totalIssues = issues.length;
const closedIssues = issues.filter((i) => i.state === 'closed');
const openIssues = issues.filter((i) => i.state !== 'closed');
const blockedOpen = openIssues.filter((i) => i.blocked);
const people = ['A', 'B', 'C', 'D'];
const byPerson = people.map((p) => {
  const all = issues.filter((i) => i.assignee === p);
  const opened = all.filter((i) => i.state !== 'closed');
  return {
    p,
    total: all.length,
    closed: all.length - opened.length,
    open: opened.length,
    openDays: opened.reduce((s, i) => s + i.estimateDays, 0),
  };
});
const statusCounts = new Map();
for (const i of openIssues) {
  const k = i.statusLabel || '未标注';
  statusCounts.set(k, (statusCounts.get(k) || 0) + 1);
}

// 2) 周工作量（open 剩余人日 / 计划总人日），按 due 归 W1–W4。
function weekOf(due) {
  if (/^W[1-4]$/i.test(due)) return due.toUpperCase();
  const m = String(due).match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (!m) return '未排期';
  const d = new Date(`${due}T00:00:00`);
  const ranges = [
    ['W1', '2026-12-15', '2026-12-20'],
    ['W2', '2026-12-21', '2026-12-27'],
    ['W3', '2026-12-28', '2027-01-03'],
    ['W4', '2027-01-04', '2027-01-08'],
  ];
  for (const [w, a, b] of ranges) {
    if (d >= new Date(`${a}T00:00:00`) && d <= new Date(`${b}T23:59:59`)) return w;
  }
  return '未排期';
}
const weeks = ['W1', 'W2', 'W3', 'W4', '未排期'].map((w) => {
  const all = issues.filter((i) => weekOf(i.due) === w);
  const opened = all.filter((i) => i.state !== 'closed');
  return {
    w,
    plan: all.reduce((s, i) => s + i.estimateDays, 0),
    remain: opened.reduce((s, i) => s + i.estimateDays, 0),
    openCount: opened.length,
  };
});

// 3) TODO(I-xx)（仅主代码；测试中的 TODO 文案不计）。
const todoCounts = new Map();
for (const file of walk(path.join(root, 'code', 'src', 'main'))) {
  if (!/\.(?:java|xml|yml|sql)$/.test(file)) continue;
  for (const m of readUtf8(file).matchAll(/TODO\((I-\d+)\)/g)) {
    todoCounts.set(m[1], (todoCounts.get(m[1]) || 0) + 1);
  }
}
const todoTotal = [...todoCounts.values()].reduce((a, b) => a + b, 0);

// 4) 自动化测试数：优先 Surefire XML；无报告时回退到测试源码注解计数。
function countTests() {
  const reportDir = path.join(root, 'code', 'target', 'surefire-reports');
  if (fs.existsSync(reportDir)) {
    const reports = fs.readdirSync(reportDir).filter((n) => /^TEST-.*\.xml$/.test(n));
    if (reports.length) {
      let sum = 0;
      for (const n of reports) {
        const xml = readUtf8(path.join(reportDir, n));
        const m = xml.match(/<testsuite\b[^>]*\btests="(\d+)"/);
        if (m) sum += Number(m[1]);
      }
      return { count: sum, source: `Surefire（${reports.length} 个报告）` };
    }
  }
  let count = 0;
  for (const file of walk(path.join(root, 'code', 'src', 'test'))) {
    if (!file.endsWith('.java')) continue;
    const text = readUtf8(file);
    count += (text.match(/@(?:Test|ParameterizedTest)\b/g) || []).length;
  }
  return { count, source: '测试源码注解（未找到 Surefire 报告）' };
}
const tests = countTests();

// 5) TC 覆盖：优先 qa CSV；未合入时使用 CN-044 后的已知基线（B-07 延期，有效 42）。
function tcCoverage() {
  const qaFile = path.join(root, 'qa', 'TC-覆盖映射-2026-12-24.csv');
  if (fs.existsSync(qaFile)) {
    const rows = parseCsv(readUtf8(qaFile));
    const head = rows[0].map((h) => h.trim());
    const verdictIdx = head.findIndex((h) => h.includes('判定'));
    if (verdictIdx >= 0) {
      let complete = 0, partial = 0, uncovered = 0, deferred = 0;
      for (const row of rows.slice(1)) {
        const tc = (row[0] || '').trim();
        const verdict = (row[verdictIdx] || '').trim();
        if (/延期|顺延/.test(verdict) || (tc === 'TC-B-07' && /延期|顺延/.test(row.join(' ')))) deferred++;
        else if (/完整覆盖/.test(verdict)) complete++;
        else if (/部分覆盖/.test(verdict)) partial++;
        else uncovered++;
      }
      return { complete, partial, uncovered, deferred, total: complete + partial + uncovered, source: 'qa/TC-覆盖映射-2026-12-24.csv' };
    }
  }
  return { complete: 0, partial: 4, uncovered: 38, deferred: 1, total: 42, source: 'CN-044/D 映射基线（qa CSV 未合入 main）' };
}
const tc = tcCoverage();

// 6) 文档校验状态（复用 CI 脚本）。
function runCheck(name) {
  const script = path.join(root, 'code', 'scripts', 'ci', name);
  if (!fs.existsSync(script)) return 'N/A';
  try {
    execFileSync(process.execPath, [script, '--root', root], { cwd: root, stdio: 'ignore' });
    return 'PASS';
  } catch {
    return 'FAIL';
  }
}
const docsCheck = runCheck('check-docs.mjs');
const apiDocCheck = runCheck('check-api-doc.mjs');

const fmtDays = (n) => (Number.isInteger(n) ? `${n}.0` : n.toFixed(1));
const date = new Date();
const pad = (n) => String(n).padStart(2, '0');
const today = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;

const lines = [
  `> 生成日期：${today}；数据源：\`docs/issues.csv\`（${totalIssues} 条）+ \`docs/dashboard/data.json\` 快照${dashboard ? '' : '（缺失，state 按 open 兜底）'}。`,
  '',
  `- **Issue**：${totalIssues} 条；closed ${closedIssues.length} / open ${openIssues.length}；open 中 \`blocked\` ${blockedOpen.length}（${blockedOpen.map((i) => i.id).join('、') || '无'}）；状态标签：${[...statusCounts.entries()].map(([k, v]) => `${k} ${v}`).join('、') || '无'}。`,
  `- **按人（open/closed，剩余人日）**：${byPerson.map((x) => `${x.p} ${x.open}/${x.closed}（${fmtDays(x.openDays)} d）`).join('；')}。`,
  `- **周工作量（open 剩余 / 计划总）**：${weeks.map((x) => `${x.w} ${fmtDays(x.remain)} / ${fmtDays(x.plan)} d（open ${x.openCount}）`).join('；')}。`,
  `- **自动化测试**：${tests.count} 条（${tests.source}）。`,
  `- **TC 覆盖**：有效 ${tc.total} 条；完整 ${tc.complete}、部分 ${tc.partial}、未覆盖 ${tc.uncovered}、延期 ${tc.deferred}（来源：${tc.source}）。`,
  `- **TODO(I-xx)**：${todoTotal} 处；按 Issue：${[...todoCounts.entries()].sort().map(([k, v]) => `${k}×${v}`).join('、') || '无'}。`,
  `- **文档校验**：check-docs=${docsCheck}；check-api-doc=${apiDocCheck}。`,
];
const block = ['<!-- METRICS:START -->', ...lines, '<!-- METRICS:END -->'].join('\n');

if (writeStatus) {
  const statusFile = path.join(root, 'docs', 'STATUS.md');
  let text = readUtf8(statusFile);
  const eol = text.includes('\r\n') ? '\r\n' : '\n';
  const rendered = block.split('\n').join(eol);
  const re = /<!-- METRICS:START -->[\s\S]*?<!-- METRICS:END -->/;
  if (re.test(text)) {
    text = text.replace(re, rendered);
  } else {
    if (!text.endsWith(eol)) text += eol;
    text += `${eol}## 7 度量快照（I-65 自动生成）${eol}${eol}> 由 \`code/scripts/metrics.mjs --write\` 生成；每周五演示前更新。${eol}${eol}${rendered}${eol}`;
  }
  fs.writeFileSync(statusFile, text, 'utf8');
  console.log(`[metrics] 已回填 docs/STATUS.md（${today}）`);
}
console.log(block);
