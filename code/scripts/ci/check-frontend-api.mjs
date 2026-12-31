// 递点 · 前端接口快照与调用校验
// 快照 = docs/08 §7 契约路由 + 后端 Controller 实际路由；前端存在时再校验其 http 调用均命中快照。
// 用法：node code/scripts/ci/check-frontend-api.mjs [--check] [--update] [--root <repo>]
import fs from 'node:fs';
import path from 'node:path';
import {
  parseArgs, resolveRoot, readUtf8, parseContract08, parseControllers,
  parseFrontendApiCalls, routeKey, compareMethods,
} from './api-contract.mjs';

const args = parseArgs();
const root = resolveRoot(args.root);
const snapshotPath = path.join(root, 'docs', 'api', 'frontend-api-snapshot.json');
const errors = [];
const notes = [];

const d08 = parseContract08(readUtf8(path.join(root, 'docs', '08-接口约束规约.md')));
const controllers = parseControllers(root);
const frontend = parseFrontendApiCalls(root);

function sortRoutes(routes) {
  return [...routes].sort((a, b) => {
    if (a.group !== b.group) return (a.group ?? 0) - (b.group ?? 0);
    const m = compareMethods(a.method, b.method);
    if (m !== 0) return m;
    return a.path.localeCompare(b.path);
  });
}

const contractRoutes = sortRoutes(d08.routes.map((r) => ({
  group: r.group,
  method: r.method,
  path: r.path,
  ...(r.optional ? { optional: true } : {}),
})));
const backendRoutes = sortRoutes(controllers.routes.map((r) => ({ method: r.method, path: r.path })));

const snapshot = {
  schemaVersion: 1,
  description: '递点前端接口契约快照：由 docs/08 §7 与后端 Controller 生成；前端 API 调用必须命中本快照。',
  contractSource: 'docs/08-接口约束规约.md §7',
  contractGroups: d08.groups.length,
  contractRoutes,
  backendRoutes,
};

// 1) 前端调用校验（有 code/frontend 时）。
const contractPairs = new Set(contractRoutes.map(routeKey));
if (frontend.present) {
  for (const call of frontend.calls) {
    const key = routeKey(call);
    if (!contractPairs.has(key)) {
      errors.push(`前端 http 调用未命中接口快照：${key}（${call.file}:${call.line}）`);
    }
  }
  const matched = frontend.calls.filter((c) => contractPairs.has(routeKey(c))).length;
  notes.push(`前端调用=${frontend.calls.length}，命中快照=${matched}，扫描文件=${frontend.files.length}`);
} else {
  notes.push('未检出 code/frontend/package.json，跳过前端调用检查（仅校验接口快照）');
}

// 2) 快照文件更新/比对。
const generatedText = `${JSON.stringify(snapshot, null, 2)}\n`;
const generatedNormalized = generatedText.replace(/\r\n/g, '\n');
let committedNormalized = '';
if (fs.existsSync(snapshotPath)) committedNormalized = readUtf8(snapshotPath).replace(/\r\n/g, '\n');

if (args.update) {
  fs.mkdirSync(path.dirname(snapshotPath), { recursive: true });
  fs.writeFileSync(snapshotPath, generatedText, 'utf8');
  notes.push(`快照已更新：${path.relative(root, snapshotPath).replace(/\\/g, '/')}`);
} else if (!fs.existsSync(snapshotPath)) {
  errors.push(`缺少接口快照 ${path.relative(root, snapshotPath).replace(/\\/g, '/')}；请运行 node code/scripts/ci/check-frontend-api.mjs --update`);
} else if (committedNormalized !== generatedNormalized) {
  errors.push('接口快照与当前 docs/08 §7 / Controller 不一致；确认契约变更后运行 node code/scripts/ci/check-frontend-api.mjs --update 并提交快照');
} else {
  notes.push('接口快照与当前契约/后端路由一致');
}

console.log(`[frontend-api] 契约组=${snapshot.contractGroups}，快照路由=${contractRoutes.length}，后端路由=${backendRoutes.length}`);
for (const n of notes) console.log(`[frontend-api] 提示：${n}`);

if (errors.length) {
  console.error(`\n[FAIL] 前端接口快照/调用校验失败（${errors.length} 项）：`);
  for (const e of errors) console.error(`  - ${e}`);
  process.exit(1);
}
console.log('[OK] 前端接口快照校验通过。');
