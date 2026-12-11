import fs from "node:fs";
import path from "node:path";

const DOCS = "E:/软件工程/SFT_project/docs";
const OUT = path.join(DOCS, "export");
fs.mkdirSync(OUT, { recursive: true });

const esc = (s) => s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

const css = `
@page { size: A4; margin: 18mm 16mm; }
body { font-family: "Segoe UI","Microsoft YaHei",sans-serif; font-size: 10.5pt; line-height: 1.6; color:#111; }
h1 { font-size: 20pt; margin: 0 0 14pt; page-break-before: always; }
h2 { font-size: 15pt; margin: 18pt 0 8pt; border-bottom: 1px solid #ddd; padding-bottom: 3pt; }
h3 { font-size: 12.5pt; margin: 14pt 0 6pt; }
h4 { font-size: 11pt; margin: 10pt 0 4pt; }
p { margin: 4pt 0; text-align: justify; }
table { border-collapse: collapse; width: 100%; margin: 6pt 0 10pt; font-size: 9pt; page-break-inside: auto; }
th, td { border: 1px solid #999; padding: 3pt 4pt; vertical-align: top; }
th { background: #f2f2f2; }
pre { background:#f6f6f6; border:1px solid #ddd; padding:6pt; font-size:8.5pt; white-space:pre-wrap; page-break-inside: avoid; }
code { background:#f3f3f3; padding:0 2pt; font-family: Consolas,monospace; font-size:9pt; }
blockquote { margin: 6pt 0; padding: 4pt 8pt; border-left: 3px solid #999; color:#333; background:#fafafa; }
img { max-width: 100%; }
ul, ol { margin: 4pt 0 4pt 18pt; }
.meta { color:#555; font-size: 9.5pt; margin-bottom: 10pt; }
`;

function inline(s) {
  let t = esc(s);
  t = t.replace(/!\[([^\]]*)\]\(<([^>]+)>\)/g, (m, alt, src) => {
    const p = path.resolve(DOCS, src);
    try {
      const b = fs.readFileSync(p);
      const ext = path.extname(p).slice(1).toLowerCase();
      const mime = ext === "jpg" ? "jpeg" : ext;
      return `<img alt="${alt}" src="data:image/${mime};base64,${b.toString("base64")}">`;
    } catch { return `[缺失图片: ${src}]`; }
  });
  t = t.replace(/`([^`]+)`/g, "<code>$1</code>");
  t = t.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
  t = t.replace(/\[([^\]]+)\]\(([^)]+)\)/g, "$1");
  return t;
}

function convert(md) {
  const lines = md.split(/\r?\n/);
  const out = [];
  let i = 0, inCode = false, codeBuf = [], inTable = false, tableBuf = [];
  const flushTable = () => {
    if (!tableBuf.length) return;
    const rows = tableBuf.filter((r) => !/^\|[\s\-:|]+\|$/.test(r));
    const cells = (r) => r.replace(/^\||\|$/g, "").split(/(?<!\\)\|/).map((c) => inline(c.trim()));
    out.push("<table>");
    rows.forEach((r, idx) => {
      const tag = idx === 0 ? "th" : "td";
      out.push("<tr>" + cells(r).map((c) => `<${tag}>${c}</${tag}>`).join("") + "</tr>");
    });
    out.push("</table>");
    tableBuf = []; inTable = false;
  };
  for (; i < lines.length; i++) {
    const line = lines[i];
    if (line.startsWith("```")) {
      if (inCode) { out.push(`<pre>${esc(codeBuf.join("\n"))}</pre>`); codeBuf = []; inCode = false; }
      else { inCode = true; }
      continue;
    }
    if (inCode) { codeBuf.push(line); continue; }
    if (/^\|.*\|$/.test(line.trim())) { inTable = true; tableBuf.push(line.trim()); continue; }
    if (inTable) flushTable();
    if (/^#{1,4}\s/.test(line)) {
      const m = line.match(/^(#{1,4})\s+(.*)$/);
      out.push(`<h${m[1].length}>${inline(m[2])}</h${m[1].length}>`);
      continue;
    }
    if (/^\s*[-*]\s+/.test(line)) { out.push(`<ul><li>${inline(line.replace(/^\s*[-*]\s+/, ""))}</li></ul>`); continue; }
    if (/^\s*\d+\.\s+/.test(line)) { out.push(`<ol><li>${inline(line.replace(/^\s*\d+\.\s+/, ""))}</li></ol>`); continue; }
    if (/^>\s?/.test(line)) { out.push(`<blockquote>${inline(line.replace(/^>\s?/, ""))}</blockquote>`); continue; }
    if (line.trim() === "" || line.trim() === "---") continue;
    out.push(`<p>${inline(line)}</p>`);
  }
  if (inCode) out.push(`<pre>${esc(codeBuf.join("\n"))}</pre>`);
  flushTable();
  return out.join("\n");
}

// merge adjacent list items crudely
const tidy = (h) => h.replace(/<\/ul>\s*<ul>/g, "").replace(/<\/ol>\s*<ol>/g, "");

const files = fs.readdirSync(DOCS).filter((f) => /^0[1-4]-.*\.md$/.test(f)).sort();
const docs = files.map((f) => ({ f, h: `<h1>${inline(f.replace(/\.md$/, ""))}</h1>\n` + tidy(convert(fs.readFileSync(path.join(DOCS, f), "utf8"))) }));
const html = `<!doctype html><html><head><meta charset="utf-8"><title>递点 · 规约文档</title><style>${css}</style></head><body>${docs.map((d) => d.h).join("\n")}</body></html>`;
fs.writeFileSync(path.join(OUT, "递点-规约合集.html"), html, "utf8");
console.log("ok", files.join(","), "bytes", html.length);
