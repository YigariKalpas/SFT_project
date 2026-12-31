// 递点 · 接口-文档一致性校验（I-67 的可执行实现）
// 对比：docs/08 §7 接口清单 ↔ Controller 路由 ↔ docs/03 §2.3 请求路径 ↔ docs/04 §5.2 DTO/VO 类。
// 用法：node code/scripts/ci/check-api-doc.mjs [--root <repo>]
import fs from 'node:fs';
import path from 'node:path';
import {
  parseArgs, resolveRoot, readUtf8, parseContract08, parse03Paths,
  parseControllers, routeKey,
} from './api-contract.mjs';

const args = parseArgs();
const root = resolveRoot(args.root);
const errors = [];
const notes = [];

const d08 = parseContract08(readUtf8(path.join(root, 'docs', '08-接口约束规约.md')));
const d03 = parse03Paths(readUtf8(path.join(root, 'docs', '03-概要设计规约.md')));
const controllers = parseControllers(root);

const contractPairs = new Set(d08.routes.map(routeKey));
const controllerPairs = new Set(controllers.routes.map(routeKey));
const d03Paths = new Set(d03);
const knownAliases = new Set(['POST /api/task/batch/run']);
// docs/08 §7 (22) 的扩展读取接口，docs/03 §2.3 只列出查询主接口（既有基线差异，不阻断校验）。
const known03Extensions = new Set(['POST /api/messages/{id}/read']);
// docs/04 §5.2 已列出但结算骨架尚未建类的 VO（I-42 后续实现）；新增缺失必须失败。
const knownMissingDto = new Set(['RiderBriefVO']);

if (d08.groups.length !== 28) {
  errors.push(`docs/08 §7 接口组数量应为 28，实际 ${d08.groups.length}`);
}
const groupNos = d08.groups.map((g) => g.no).sort((a, b) => a - b);
for (let i = 1; i <= 28; i++) {
  if (!groupNos.includes(i)) errors.push(`docs/08 §7 缺少接口组 (${i})`);
}

for (const group of d08.groups) {
  if (!group.routes.length) {
    errors.push(`(${group.no}) 未解析出路由：${group.routeText}`);
    continue;
  }

  // 精确路由（非可选路径）必须由 Controller 提供。
  for (const r of group.routes.filter((x) => !x.optional)) {
    if (!controllerPairs.has(routeKey(r))) {
      errors.push(`(${group.no}) ${r.method} ${r.path} 在 Controller 中缺失`);
    }
  }

  // 可选路径组（如 /api/user/address[/{id}]）按组校验路径与方法覆盖，
  // 不把文档的简写误判为「每个方法都支持每个路径」。
  if (group.routes.some((x) => x.optional)) {
    const cPaths = new Set(controllers.routes.map((r) => r.path));
    for (const p of group.paths) {
      if (!cPaths.has(p)) errors.push(`(${group.no}) 可选路径 ${p} 在 Controller 中缺失`);
    }
    for (const method of group.methods) {
      const hit = controllers.routes.some((r) => r.method === method && group.paths.includes(r.path));
      if (!hit) errors.push(`(${group.no}) 方法 ${method} 在 Controller 中未覆盖该组任一可选路径`);
    }
    const matchedOptional = group.routes
      .filter((r) => r.optional && controllerPairs.has(routeKey(r)))
      .map((r) => `${r.method} ${r.path}`);
    notes.push(`(${group.no}) 可选路径组匹配：${matchedOptional.join('、') || '无'}`);
  }

  // docs/03 §2.3 的请求路径必须覆盖 docs/08 中该组所有路径。
  for (const p of group.paths) {
    if (!d03Paths.has(p)) {
      const extension = group.routes.find((r) => r.path === p && known03Extensions.has(routeKey(r)));
      if (extension) {
        notes.push(`(${group.no}) ${routeKey(extension)} 为 docs/08 §7 扩展接口，docs/03 §2.3 未单列（基线允许）`);
      } else {
        errors.push(`(${group.no}) 路径 ${p} 在 docs/03 §2.3「请求路径」中缺失`);
      }
    }
  }
}

// 反向检查：Controller 路由必须在 docs/08 §7 中登记（保留兼容别名除外）。
for (const r of controllers.routes) {
  const key = routeKey(r);
  if (knownAliases.has(key)) continue;
  if (!contractPairs.has(key)) {
    errors.push(`Controller 路由未登记于 docs/08 §7：${key}（${r.file}:${r.line}）`);
  }
}

// docs/04 §5.2 的 DTO/VO 名称必须能在源码中找到类（历史缺口显式登记，不静默忽略）。
const d04Text = readUtf8(path.join(root, 'docs', '04-详细设计规约.md'));
const d04Lines = d04Text.split(/\r?\n/);
const dtoNames = new Set();
let inDtoSection = false;
for (const line of d04Lines) {
  if (/^### 5\.2\s/.test(line)) { inDtoSection = true; continue; }
  if (inDtoSection && /^### 5\.3\s/.test(line)) break;
  if (!inDtoSection) continue;
  for (const m of line.matchAll(/`([A-Za-z][A-Za-z0-9]*(?:DTO|VO))`/g)) dtoNames.add(m[1]);
}
const javaClasses = new Set();
const walkJava = (dir) => {
  if (!fs.existsSync(dir)) return;
  for (const ent of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, ent.name);
    if (ent.isDirectory()) walkJava(full);
    else if (ent.isFile() && ent.name.endsWith('.java')) javaClasses.add(ent.name.slice(0, -5));
  }
};
walkJava(path.join(root, 'code', 'src', 'main', 'java'));
for (const name of [...dtoNames].sort()) {
  if (javaClasses.has(name)) continue;
  if (knownMissingDto.has(name)) {
    notes.push(`docs/04 §5.2 DTO/VO ${name} 尚无源码类（基线缺口，不阻断校验）`);
  } else {
    errors.push(`docs/04 §5.2 DTO/VO ${name} 在源码中缺少同名类`);
  }
}

const d03Extra = d03.filter((p) => !contractPairs.has(`GET ${p}`) && ![...contractPairs].some((k) => k.endsWith(` ${p}`)));
if (d03Extra.length) notes.push(`docs/03 §2.3 路径多于 08 §7 的组合（提示）：${d03Extra.join('、')}`);

console.log(`[api-doc] 08 接口组=${d08.groups.length}，08 归一化路由=${d08.routes.length}，03 路径=${d03.length}，Controller=${controllers.files.length} 个/路由=${controllers.routes.length}`);
console.log(`[api-doc] Controller 对照：08 路由全部可达=${d08.routes.filter((r) => controllerPairs.has(routeKey(r))).length}/${d08.routes.length}，兼容别名=${knownAliases.size}`);
for (const n of notes) console.log(`[api-doc] 提示：${n}`);

if (errors.length) {
  console.error(`\n[FAIL] 接口-文档一致性校验失败（${errors.length} 项）：`);
  for (const e of errors) console.error(`  - ${e}`);
  process.exit(1);
}
console.log('[OK] docs/08 §7 ↔ Controller ↔ docs/03 §2.3 接口路径/方法一致（兼容别名已登记）。');
