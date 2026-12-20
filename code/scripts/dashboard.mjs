// 递点 · 协作看板生成器（A 端框架）
// 用法：node code/scripts/dashboard.mjs [--offline]
// 数据：docs/issues.csv + GitHub Issues（GITHUB_TOKEN 存在时实时拉取；否则读取 docs/dashboard/data.json 快照）
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..', '..');
const CSV_FILE = path.join(ROOT, 'docs', 'issues.csv');
const OUT_DIR = path.join(ROOT, 'docs', 'dashboard');
const OUT_HTML = path.join(OUT_DIR, 'index.html');
const OUT_DATA = path.join(OUT_DIR, 'data.json');
const TEMPLATE = path.join(ROOT, 'code', 'dashboard', 'template.html');
const REPO = 'YigariKalpas/SFT_project';
const REPO_URL = `https://github.com/${REPO}`;
const offline = process.argv.includes('--offline');
const token = process.env.GITHUB_TOKEN || process.env.GH_TOKEN || '';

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
      if (row.some(x => x !== '')) rows.push(row);
      row = [];
    } else field += c;
  }
  if (field !== '' || row.length) { row.push(field); if (row.some(x => x !== '')) rows.push(row); }
  // strip BOM from first cell
  if (rows.length && rows[0][0]) rows[0][0] = rows[0][0].replace(/^\uFEFF/, '');
  return rows;
}

function readIssuesCsv() {
  const rows = parseCsv(fs.readFileSync(CSV_FILE, 'utf8'));
  const headers = rows[0].map(h => h.trim());
  return rows.slice(1).map(r => {
    const o = {};
    headers.forEach((h, idx) => { o[h] = (r[idx] ?? '').trim(); });
    return o;
  });
}

function nowIsoLocal() {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  const off = -d.getTimezoneOffset();
  const sign = off >= 0 ? '+' : '-';
  const oh = pad(Math.floor(Math.abs(off) / 60));
  const om = pad(Math.abs(off) % 60);
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}${sign}${oh}:${om}`;
}

async function githubGet(url) {
  const res = await fetch(url, {
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/vnd.github+json',
      'X-GitHub-Api-Version': '2022-11-28',
      'User-Agent': 'didian-dashboard'
    }
  });
  if (!res.ok) throw new Error(`GitHub API ${res.status} for ${url}`);
  return res.json();
}

async function fetchLiveIssues() {
  if (!token) throw new Error('no token');
  const all = [];
  for (let page = 1; page <= 5; page++) {
    const batch = await githubGet(`https://api.github.com/repos/${REPO}/issues?state=all&per_page=100&page=${page}`);
    if (!Array.isArray(batch)) throw new Error('unexpected issues response');
    const filtered = batch.filter(i => !i.pull_request);
    all.push(...filtered);
    if (batch.length < 100) break;
  }
  return all;
}

function normalizeLabels(labels) {
  if (!Array.isArray(labels)) return [];
  return labels.map(l => typeof l === 'string' ? l : (l?.name || '')).filter(Boolean);
}

function buildData(csvRows, liveMap, fallbackData) {
  const fallbackById = new Map();
  if (fallbackData && Array.isArray(fallbackData.issues)) fallbackData.issues.forEach(i => fallbackById.set(i.id, i));
  const oldIssueById = new Map();
  if (liveMap) {
    for (const i of liveMap.values()) {
      const m = /Issue 编号：\*\*(I-\d+)\*\*/.exec(i.body || '');
      if (m) oldIssueById.set(m[1], i);
    }
  }
  const issues = csvRows.map(r => {
    const live = oldIssueById.get(r.id) || null;
    const prev = fallbackById.get(r.id) || null;
    const labels = live ? normalizeLabels(live.labels) : (prev?.labels || r.labels.split(',').map(s => s.trim()).filter(Boolean));
    const liveAssignees = live ? (live.assignees || []).map(a => a.login).filter(Boolean) : (prev?.assigneeAccount ? [prev.assigneeAccount] : []);
    const state = live ? live.state : (prev?.state || 'open');
    const statusLabel = labels.filter(l => l.startsWith('状态：')).map(l => l.slice(3))[0] || '';
    const priority = labels.filter(l => l.startsWith('prio:')).map(l => l.slice(5))[0] || '';
    return {
      id: r.id,
      number: live ? live.number : (prev?.number || 0),
      title: live ? live.title : (r.title || prev?.title || ''),
      labels,
      milestone: live ? (live.milestone?.title || '') : (prev?.milestone || r.milestone || ''),
      assigneeCode: r.assignee || prev?.assigneeCode || '',
      assigneeAccount: liveAssignees.join(',') || prev?.assigneeAccount || '',
      assignees: liveAssignees,
      state,
      stateReason: live ? (live.state_reason || '') : (prev?.stateReason || ''),
      updatedAt: live ? (live.updated_at || '') : (prev?.updatedAt || ''),
      htmlUrl: live ? (live.html_url || `${REPO_URL}/issues/${live.number}`) : (prev?.htmlUrl || ''),
      due: r.due || prev?.due || '',
      estimateDays: r.estimate_days ? Number(r.estimate_days) : (prev?.estimateDays ?? ''),
      dependsOn: r.depends_on || '',
      acceptance: r.acceptance || '',
      priority,
      statusLabel,
      blocked: labels.includes('blocked')
    };
  }).sort((a, b) => (a.number || 9999) - (b.number || 9999));

  const accountByCode = {};
  issues.forEach(i => { if (i.assigneeCode && i.assigneeAccount) accountByCode[i.assigneeCode] = i.assigneeAccount.split(',')[0]; });
  const defaults = { A: 'YigariKalpas', B: 'Rayrayrayray35', C: '', D: 'zzih1205' };
  const roles = {
    A: '组长 · 工程 / 文档 / 过程控制',
    B: '后端 · 驿站与任务',
    C: '后端 · 用户与计酬',
    D: '前端与测试质量'
  };
  const people = ['A', 'B', 'C', 'D'].map(code => ({
    code,
    account: accountByCode[code] || defaults[code] || '未关联',
    role: roles[code]
  }));

  return {
    generatedAt: nowIsoLocal(),
    generatedBy: 'A 端 · code/scripts/dashboard.mjs',
    source: liveMap ? 'docs/issues.csv + GitHub API（实时）' : 'docs/issues.csv + 本地快照（离线）',
    repo: REPO_URL,
    freeze: {
      cn: 'CN-030',
      title: '统一基本口径冻结决议（2026-12-20）',
      effective: '拟 2026-12-20 18:00 生效',
      desc: 'B/C/D 全部反馈已汇总；A 逐项裁决 F-01..F-19（用户名/密码、注册角色、1003 登录锁定、有效日 delivered_at、单件 parcel_id、取整裁剪、取件码/人工核销、UI 动作、计价等）。请于 2026-12-20 18:00 前在 #42/#43 确认或提出具体异议；冻结后变更走 CN 单。'
    },
    meta: {
      tests: 12,
      smoke: 6,
      issueTotal: issues.length
    },
    links: {
      freeze: '../records/口径冻结决议-2026-12-20.md',
      feedback: '../15-PR与Issue提交反馈规范.md',
      launch: '../13-启动待办清单.md',
      plan: '../06-实施计划与Issue分工.md',
      quality: '../12-过程管理与质量控制.md',
      docs: '../',
      quick_issues: `${REPO_URL}/issues`,
      quick_docs: '../',
      quick_launch: '../13-启动待办清单.md',
      quick_plan: '../06-实施计划与Issue分工.md',
      quick_quality: '../12-过程管理与质量控制.md'
    },
    issues,
    people
  };
}

function writeOutput(data) {
  fs.mkdirSync(OUT_DIR, { recursive: true });
  fs.writeFileSync(OUT_DATA, JSON.stringify(data, null, 2), 'utf8');
  const template = fs.readFileSync(TEMPLATE, 'utf8');
  const json = JSON.stringify(data)
    .replace(/</g, '\\u003c')
    .replace(/>/g, '\\u003e')
    .replace(/&/g, '\\u0026');
  const html = template.replace('/*__DATA__*/null', json);
  fs.writeFileSync(OUT_HTML, html, 'utf8');
  const closed = data.issues.filter(i => i.state === 'closed').length;
  console.log(`[OK] dashboard -> ${path.relative(ROOT, OUT_HTML)}`);
  console.log(`     issues=${data.issues.length} closed=${closed} open=${data.issues.length - closed} source=${data.source}`);
}

async function main() {
  const csvRows = readIssuesCsv();
  if (offline) {
    if (!fs.existsSync(OUT_DATA)) throw new Error(`离线模式需要已有快照 ${OUT_DATA}`);
    const data = JSON.parse(fs.readFileSync(OUT_DATA, 'utf8'));
    data.generatedAt = nowIsoLocal();
    data.source = 'docs/issues.csv + 本地快照（离线）';
    writeOutput(data);
    return;
  }
  let liveMap = null;
  if (!token) console.warn('[warn] 未设置 GITHUB_TOKEN，尝试使用本地快照（见 docs/dashboard/data.json）');
  else {
    try {
      const live = await fetchLiveIssues();
      liveMap = new Map(live.map(i => [i.number, i]));
      console.log(`[info] GitHub API live issues=${live.length}`);
    } catch (e) {
      console.warn('[warn] GitHub API 不可用：' + e.message + '；回退本地快照');
    }
  }
  if (liveMap) {
    writeOutput(buildData(csvRows, liveMap, fs.existsSync(OUT_DATA) ? JSON.parse(fs.readFileSync(OUT_DATA, 'utf8')) : null));
  } else {
    if (!fs.existsSync(OUT_DATA)) throw new Error('无 GitHub 数据且无本地快照，请设置 GITHUB_TOKEN 或先联网生成一次');
    const data = JSON.parse(fs.readFileSync(OUT_DATA, 'utf8'));
    data.generatedAt = nowIsoLocal();
    data.source = 'docs/issues.csv + 本地快照（离线）';
    writeOutput(data);
  }
}

main().catch(err => { console.error('[FAIL] ' + (err && err.message ? err.message : err)); process.exit(1); });
