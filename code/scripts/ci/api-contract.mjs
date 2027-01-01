// 递点 · CI 接口契约解析公共库
// 供 check-api-doc.mjs 与 check-frontend-api.mjs 共用，不修改业务代码。
import fs from 'node:fs';
import path from 'node:path';

export const METHOD_ORDER = ['GET', 'POST', 'PUT', 'DELETE', 'PATCH'];
const HTTP_METHODS = new Set(METHOD_ORDER);

export function parseArgs(argv = process.argv.slice(2)) {
  const args = { _: [] };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === '--root') args.root = argv[++i];
    else if (a.startsWith('--root=')) args.root = a.slice('--root='.length);
    else if (a === '--update') args.update = true;
    else if (a === '--check') args.check = true;
    else if (a === '--report') args.report = argv[++i];
    else args._.push(a);
  }
  return args;
}

export function resolveRoot(arg) {
  const root = path.resolve(arg || process.env.DIDIAN_ROOT || path.resolve(process.cwd()));
  if (!fs.existsSync(path.join(root, 'docs', '08-接口约束规约.md'))) {
    throw new Error(`不是递点仓库根目录（未找到 docs/08-接口约束规约.md）：${root}`);
  }
  return root;
}

export function readUtf8(file) {
  return fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, '');
}

export function joinPaths(base, sub) {
  const b = (base || '').replace(/\\/g, '/').replace(/\/+$/, '');
  const s = (sub || '').replace(/\\/g, '/').replace(/^\/+/, '');
  const joined = `/${[b, s].filter(Boolean).join('/')}`.replace(/\/+/g, '/');
  return joined.length > 1 ? joined.replace(/\/$/, '') : joined;
}

export function normalizeBasicPath(raw) {
  let s = String(raw || '').trim();
  s = s.split('?')[0].split('#')[0];
  s = s.replace(/\\/g, '/');
  s = s.replace(/\$\{[^}]+\}/g, '{id}');
  s = s.replace(/\/+/g, '/');
  if (s.length > 1) s = s.replace(/\/$/, '');
  return s;
}

export function normalizeApiPath(raw) {
  let s = normalizeBasicPath(raw);
  if (!s.startsWith('/')) s = `/${s}`;
  if (s === '/api') return s;
  if (!s.startsWith('/api/')) s = `/api${s}`;
  return s.replace(/\/+/g, '/');
}

export function routeKey(route) {
  return `${route.method.toUpperCase()} ${normalizeApiPath(route.path)}`;
}

export function compareMethods(a, b) {
  return METHOD_ORDER.indexOf(a) - METHOD_ORDER.indexOf(b);
}

function expandOptional(rawPath) {
  const m = rawPath.match(/^(.*)\[([^\]]+)\]$/);
  if (!m) return { paths: [rawPath], optional: false };
  const suffix = m[2].startsWith('/') ? m[2] : `/${m[2]}`;
  return { paths: [m[1], `${m[1]}${suffix}`], optional: true };
}

/**
 * 解析 docs/08 §7 接口表：返回 28 个组的原始语义与归一化路由。
 * 对 `[/{id}]` 这类可选路径展开为两条并标记 optional，供快照与兼容检查使用。
 */
export function parseContract08(mdText) {
  const lines = mdText.split(/\r?\n/);
  const groups = [];
  const routes = [];
  let inSection = false;

  for (const line of lines) {
    if (/^## 7\s/.test(line)) { inSection = true; continue; }
    if (inSection && /^## 8\s/.test(line)) break;
    if (!inSection) continue;

    const row = line.match(/^\|\s*\((\d+)\)\s*\|/);
    if (!row) continue;
    const cells = line.split('|');
    const routeCell = cells[2] || '';
    const tokens = [...routeCell.matchAll(/`([^`]+)`/g)].map((m) => m[1].trim());
    const group = {
      no: Number(row[1]),
      routeText: routeCell.trim(),
      routes: [],
      methods: new Set(),
      paths: new Set(),
    };

    let lastMethods = [];
    let lastPath = '';
    for (const token of tokens) {
      const full = token.match(/^([A-Z/]+)\s+(\/api\/\S+)$/);
      if (full) {
        const methods = full[1].split('/').filter((m) => HTTP_METHODS.has(m));
        if (!methods.length) continue;
        const expanded = expandOptional(full[2]);
        for (const p of expanded.paths) {
          for (const method of methods) {
            group.routes.push({ group: group.no, method, path: p, optional: expanded.optional });
            group.methods.add(method);
            group.paths.add(p);
          }
        }
        lastMethods = methods;
        lastPath = expanded.paths[0];
        continue;
      }

      if (token.startsWith('/')) {
        let raw = token;
        if (raw.includes('[')) {
          // 仅 08 §7 的段末可选参数使用该形式；此处保留通用处理。
          const exp = expandOptional(raw.startsWith('/api/') ? raw : joinPaths(lastPath.replace(/\/[^/]+$/, ''), raw));
          for (const p of exp.paths) {
            for (const method of lastMethods) {
              group.routes.push({ group: group.no, method, path: p, optional: exp.optional });
              group.methods.add(method);
              group.paths.add(p);
            }
          }
          lastPath = exp.paths[0];
          continue;
        }
        raw = raw.startsWith('/api/') ? raw : joinPaths(lastPath.replace(/\/[^/]+$/, ''), raw);
        for (const method of lastMethods) {
          group.routes.push({ group: group.no, method, path: raw, optional: false });
          group.methods.add(method);
          group.paths.add(raw);
        }
        lastPath = raw;
      }
    }

    // 去重，避免同一行重复路径产生重复快照条目。
    const seen = new Set();
    group.routes = group.routes.filter((r) => {
      const k = `${r.method} ${r.path} ${r.optional}`;
      if (seen.has(k)) return false;
      seen.add(k);
      return true;
    });
    group.methods = [...group.methods].sort(compareMethods);
    group.paths = [...group.paths].sort();
    groups.push(group);
    routes.push(...group.routes);
  }

  return { groups, routes };
}

/**
 * 解析 docs/03 §2.3 中「请求路径：」行，返回其中的 /api 路径集合。
 */
export function parse03Paths(mdText) {
  const lines = mdText.split(/\r?\n/);
  const paths = new Set();
  let inSection = false;
  for (const line of lines) {
    if (/^### 2\.3\s/.test(line)) { inSection = true; continue; }
    if (inSection && /^### 2\.4\s/.test(line)) break;
    if (!inSection || !line.includes('请求路径')) continue;
    for (const m of line.matchAll(/\/api\/[A-Za-z0-9_\-/{}.]+/g)) {
      paths.add(normalizeApiPath(m[0]));
    }
  }
  return [...paths].sort();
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

/**
 * 解析后端 Controller 的类级 @RequestMapping 与方法级 @XxxMapping 注解。
 */
export function parseControllers(root) {
  const start = path.join(root, 'code', 'src', 'main', 'java');
  const files = walk(start)
    .filter((f) => f.endsWith('Controller.java'))
    .sort((a, b) => a.localeCompare(b));
  const routes = [];
  for (const file of files) {
    const text = readUtf8(file);
    const classIdx = text.search(/\bclass\s+\w+/);
    const head = classIdx >= 0 ? text.slice(0, classIdx) : text;
    const baseMatch = head.match(/@RequestMapping\s*\(\s*(?:value\s*=\s*)?"([^"]*)"\s*\)/);
    const base = baseMatch ? baseMatch[1] : '';
    const re = /@(Get|Post|Put|Delete|Patch)Mapping(?:\s*\(\s*(?:(?:value|path)\s*=\s*)?"([^"]*)"\s*\))?/g;
    let m;
    while ((m = re.exec(text))) {
      const method = m[1].toUpperCase();
      const p = joinPaths(base, m[2] || '');
      const line = text.slice(0, m.index).split('\n').length;
      routes.push({
        method,
        path: normalizeApiPath(p),
        file: path.relative(root, file).replace(/\\/g, '/'),
        line,
      });
    }
  }
  return {
    files: files.map((f) => path.relative(root, f).replace(/\\/g, '/')),
    routes,
  };
}

/**
 * 提取前端 src 内 http.<verb>/axios.<verb> 静态路径调用。动态模板参数统一为 {id}。
 */
export function parseFrontendApiCalls(root) {
  const frontDir = path.join(root, 'code', 'frontend');
  const srcDir = path.join(frontDir, 'src');
  if (!fs.existsSync(path.join(frontDir, 'package.json'))) {
    return { present: false, files: [], calls: [] };
  }
  const files = walk(srcDir)
    .filter((f) => /\.(?:js|ts|vue)$/.test(f))
    .sort((a, b) => a.localeCompare(b));
  const calls = [];
  const re = /\b(?:http|axios)\s*\.\s*(get|post|put|delete|patch)\s*\(\s*([`'"])([\s\S]*?)\2/g;
  for (const file of files) {
    const text = readUtf8(file);
    let m;
    while ((m = re.exec(text))) {
      const raw = m[3].split('\n')[0].trim();
      if (!raw || raw.includes('${') && !raw.startsWith('/')) continue;
      let p = raw.split('?')[0];
      if (!p.startsWith('/')) p = `/${p}`;
      p = normalizeApiPath(p.replace(/\$\{[^}]+\}/g, '{id}'));
      const line = text.slice(0, m.index).split('\n').length;
      calls.push({
        method: m[1].toUpperCase(),
        path: p,
        file: path.relative(root, file).replace(/\\/g, '/'),
        line,
      });
    }
  }
  return {
    present: true,
    files: files.map((f) => path.relative(root, f).replace(/\\/g, '/')),
    calls,
  };
}
