// 生成/刷新 Visual Studio 2026 解决方案视图 DiDian.slnx（只列出文本/工程相关文件）
// 用法：node code/scripts/update-vs-slnx.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..', '..');
const outFile = path.join(root, 'DiDian.slnx');

const skipDirs = new Set(['.git', '.vs', 'node_modules', 'target', '.dsh-project-memory', '.idea', 'dist', 'build']);
const skipExt = new Set(['.png', '.jpg', '.jpeg', '.gif', '.webp', '.ico', '.docx', '.pdf', '.zip', '.jar', '.class', '.log', '.tmp', '.bak']);
const groups = {
  doc: [], java: [], resource: [], tool: [], board: [], collab: [], config: []
};
function add(group, rel) { groups[group].push(rel.split(path.sep).join('/')); }
function walk(dir, relDir = '') {
  for (const ent of fs.readdirSync(dir, { withFileTypes: true })) {
    if (ent.isDirectory()) {
      if (skipDirs.has(ent.name)) continue;
      walk(path.join(dir, ent.name), path.join(relDir, ent.name));
    } else if (ent.isFile()) {
      const rel = path.join(relDir, ent.name);
      const ext = path.extname(ent.name).toLowerCase();
      if (skipExt.has(ext)) continue;
      const p = rel.split(path.sep).join('/');
      if (p === 'DiDian.slnx') continue;
      if (p.startsWith('docs/dashboard/')) add('board', p);
      else if (p.startsWith('docs/')) add('doc', p);
      else if (p.startsWith('code/src/main/java/') || p.startsWith('code/src/test/java/')) add('java', p);
      else if (p.startsWith('code/src/main/resources/') || p.startsWith('code/src/test/resources/')) add('resource', p);
      else if (p.startsWith('code/')) add('tool', p);
      else if (p.startsWith('.github/')) add('collab', p);
      else if (['README.md', '项目骨架.md', 'tasks.vs.json', '.editorconfig', '.gitignore', '.gitattributes'].includes(p)) add('config', p);
    }
  }
}
walk(root);

const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
function folder(name, list) {
  if (!list.length) return '';
  const files = list.sort((a, b) => a.localeCompare(b, 'zh-CN')).map(p => `    <File Path="${esc(p)}" />`).join('\n');
  return `  <Folder Name="${esc(name)}">\n${files}\n  </Folder>`;
}
const parts = [
  `<?xml version="1.0" encoding="utf-8"?>`,
  `<Solution Description="递点（DiDian）课程项目：后端 Java/Maven、文档、协作与看板资源（Visual Studio 2026 文件管理视图）">`,
  folder('/文档/', groups.doc),
  folder('/代码/Java/', groups.java),
  folder('/代码/资源与配置/', groups.resource),
  folder('/脚本与工具/', groups.tool),
  folder('/看板/', groups.board),
  folder('/协作/', groups.collab),
  folder('/工程配置/', groups.config),
  `</Solution>`
].filter(Boolean).join('\n') + '\n';
fs.writeFileSync(outFile, parts, 'utf8');
const all = Object.values(groups).flat();
console.log(`[OK] ${path.relative(root, outFile)} files=${all.length}`);
console.log(`     doc=${groups.doc.length} java=${groups.java.length} resource=${groups.resource.length} tool=${groups.tool.length} board=${groups.board.length} collab=${groups.collab.length} config=${groups.config.length}`);
