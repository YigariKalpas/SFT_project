// 生成/刷新 Visual Studio 2026 解决方案视图 DiDian.slnx（前后端分离 + 模块/分层归档）
// 用法：node code/scripts/update-vs-slnx.mjs
// 说明：只调整 .slnx 的逻辑分组，不移动仓库中的实际文件，不修改业务代码。
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..', '..');
const outFile = path.join(root, 'DiDian.slnx');

const skipDirs = new Set(['.git', '.vs', 'node_modules', 'target', '.dsh-project-memory', '.idea', 'dist', 'build', '.tools', '.review']);
const skipExt = new Set(['.png', '.jpg', '.jpeg', '.gif', '.webp', '.ico', '.docx', '.pdf', '.zip', '.jar', '.class', '.log', '.tmp', '.bak']);

const backendModules = ['user', 'task', 'station', 'billing', 'notify'];
const backendLayers = ['Controller', 'Service', 'Mapper', 'Entity', 'DTO-VO', 'Test'];
const folderOrder = [
  '文档/需求与设计', '文档/测试', '文档/实施与过程', '文档/记录', '文档/归档', '文档/界面与导出', '文档/模板',
  '看板',
  ...backendModules.flatMap(m => backendLayers.map(l => `后端/${m}/${l}`)),
  '后端/common', '后端/config', '后端/启动入口', '后端/测试基线', '后端/资源', '后端/构建',
  '前端/入口与构建', '前端/路由', '前端/状态管理', '前端/接口', '前端/视图', '前端/组件', '前端/样式', '前端/静态资源', '前端/文档与截图',
  '测试与QA', '脚本与工具', '协作', '工程配置', '其他'
];
const groups = Object.fromEntries(folderOrder.map(k => [k, []]));
const modules = new Set(['user', 'task', 'station', 'billing', 'notify']);
const docReqDesign = /^(01|02|03|04|08|09)-/;
const rootConfigs = new Set(['README.md', '项目骨架.md', 'tasks.vs.json', '.editorconfig', '.gitignore', '.gitattributes']);

function add(group, rel) {
  if (!groups[group]) groups[group] = [];
  groups[group].push(rel);
}

function javaLayer(fileName) {
  if (fileName.endsWith('Controller.java')) return 'Controller';
  if (fileName.endsWith('Service.java')) return 'Service';
  if (fileName.endsWith('Mapper.java')) return 'Mapper';
  if (fileName.endsWith('DTO.java') || fileName.endsWith('VO.java')) return 'DTO-VO';
  return 'Entity';
}

function classify(p) {
  if (p === 'DiDian.slnx') return null;
  if (p.startsWith('docs/dashboard/')) return '看板';
  if (p.startsWith('docs/records/')) return '文档/记录';
  if (p.startsWith('docs/api/')) return '文档/记录';
  if (p.startsWith('docs/archive/')) return '文档/归档';
  if (p.startsWith('docs/ui/') || p.startsWith('docs/export/') || p.startsWith('docs/图片/')) return '文档/界面与导出';
  if (p.startsWith('docs/')) {
    const tail = p.slice('docs/'.length);
    if (docReqDesign.test(tail)) return '文档/需求与设计';
    if (/^05-/.test(tail)) return '文档/测试';
    return '文档/实施与过程';
  }
  if (p.startsWith('templates/')) return '文档/模板';

  if (p.startsWith('code/src/main/java/com/didian/')) {
    const rest = p.slice('code/src/main/java/com/didian/'.length);
    const seg = rest.split('/');
    if (seg.length === 1) return '后端/启动入口';
    if (modules.has(seg[0])) return `后端/${seg[0]}/${javaLayer(seg[seg.length - 1])}`;
    if (seg[0] === 'common') return '后端/common';
    if (seg[0] === 'config') return '后端/config';
    return '其他';
  }
  if (p.startsWith('code/src/test/java/com/didian/')) {
    const rest = p.slice('code/src/test/java/com/didian/'.length);
    const seg = rest.split('/');
    if (seg.length === 1) return '后端/测试基线';
    if (modules.has(seg[0])) return `后端/${seg[0]}/Test`;
    if (seg[0] === 'common') return '后端/common';
    if (seg[0] === 'config') return '后端/config';
    return '后端/测试基线';
  }
  if (p.startsWith('code/src/main/resources/') || p.startsWith('code/src/test/resources/')) return '后端/资源';
  if (p === 'code/pom.xml' || p === 'code/README.md') return '后端/构建';
  if (p.startsWith('code/scripts/') || p === 'code/dashboard/template.html') return '脚本与工具';

  if (p.startsWith('code/frontend/')) {
    const fe = p.slice('code/frontend/'.length);
    if (fe.startsWith('src/router/')) return '前端/路由';
    if (fe.startsWith('src/stores/')) return '前端/状态管理';
    if (fe.startsWith('src/api/')) return '前端/接口';
    if (fe.startsWith('src/views/')) return '前端/视图';
    if (fe.startsWith('src/components/')) return '前端/组件';
    if (fe.startsWith('src/styles/')) return '前端/样式';
    if (fe.startsWith('src/assets/')) return '前端/静态资源';
    if (fe.startsWith('docs/') || fe === 'README.md') return '前端/文档与截图';
    return '前端/入口与构建';
  }

  if (p.startsWith('qa/')) return '测试与QA';
  if (p.startsWith('.github/')) return '协作';
  if (rootConfigs.has(p)) return '工程配置';
  return '其他';
}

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
      const g = classify(p);
      if (g) add(g, p);
    }
  }
}
walk(root);

const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
function folder(name, list) {
  if (!list.length) return '';
  const files = list.sort((a, b) => a.localeCompare(b, 'zh-CN')).map(p => `    <File Path="${esc(p)}" />`).join('\n');
  return `  <Folder Name="/${esc(name)}/">\n${files}\n  </Folder>`;
}

const parts = [
  `<?xml version="1.0" encoding="utf-8"?>`,
  `<Solution Description="递点（DiDian）课程项目：前后端分离、后端按业务模块与分层归档的 Java/Maven、文档、测试与协作资源（Visual Studio 2026 文件管理视图）">`,
  ...folderOrder.map(name => folder(name, groups[name])),
  `</Solution>`
].filter(Boolean).join('\n') + '\n';
fs.writeFileSync(outFile, parts, 'utf8');

const all = Object.values(groups).flat();
console.log(`[OK] ${path.relative(root, outFile)} files=${all.length}`);
console.log('     ' + Object.entries(groups).filter(([, v]) => v.length).map(([k, v]) => `${k}=${v.length}`).join('  '));
