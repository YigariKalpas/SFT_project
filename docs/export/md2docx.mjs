import fs from "node:fs";
import path from "node:path";

const DOCS = "E:/软件工程/SFT_project/docs";
const OUT = path.join(DOCS, "export");

/* ---------- zip (store) ---------- */
const crcTable = (() => { const t = new Int32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; t[n] = c; } return t; })();
const crc32 = (b) => { let c = -1; for (let i = 0; i < b.length; i++) c = crcTable[(c ^ b[i]) & 0xff] ^ (c >>> 8); return (c ^ -1) >>> 0; };
function zip(files) {
  const locals = [], centrals = []; let off = 0;
  for (const [name, data] of files) {
    const nb = Buffer.from(name, "utf8"), d = Buffer.isBuffer(data) ? data : Buffer.from(data, "utf8"), c = crc32(d);
    const lh = Buffer.alloc(30); lh.writeUInt32LE(0x04034b50, 0); lh.writeUInt16LE(20, 4); lh.writeUInt16LE(0, 6);
    lh.writeUInt16LE(0, 8); lh.writeUInt16LE(0, 10); lh.writeUInt16LE(0, 12); lh.writeUInt32LE(c, 14);
    lh.writeUInt32LE(d.length, 18); lh.writeUInt32LE(d.length, 22); lh.writeUInt16LE(nb.length, 26); lh.writeUInt16LE(0, 28);
    const ch = Buffer.alloc(46); ch.writeUInt32LE(0x02014b50, 0); ch.writeUInt16LE(20, 4); ch.writeUInt16LE(20, 6);
    ch.writeUInt16LE(0, 8); ch.writeUInt16LE(0, 10); ch.writeUInt16LE(0, 12); ch.writeUInt16LE(0, 14); ch.writeUInt32LE(c, 16);
    ch.writeUInt32LE(d.length, 20); ch.writeUInt32LE(d.length, 24); ch.writeUInt16LE(nb.length, 28); ch.writeUInt16LE(0, 30);
    ch.writeUInt16LE(0, 32); ch.writeUInt16LE(0, 34); ch.writeUInt16LE(0, 36); ch.writeUInt32LE(0, 38); ch.writeUInt32LE(off, 42);
    locals.push(lh, nb, d); centrals.push(ch, nb); off += 30 + nb.length + d.length;
  }
  const cd = Buffer.concat(centrals), eocd = Buffer.alloc(22);
  eocd.writeUInt32LE(0x06054b50, 0); eocd.writeUInt16LE(files.length, 8); eocd.writeUInt16LE(files.length, 10);
  eocd.writeUInt32LE(cd.length, 12); eocd.writeUInt32LE(off, 16);
  return Buffer.concat([...locals, cd, eocd]);
}

/* ---------- docx helpers ---------- */
const X = (s) => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
const emu = (px) => Math.round(px * 9525);
let rels = [], media = [];
const T = (t) => `<w:t xml:space="preserve">${X(t)}</w:t>`;
const run = (t, { bold = false, mono = false, size = 21 } = {}) => `<w:r><w:rPr>${mono ? '<w:rFonts w:ascii="Consolas" w:hAnsi="Consolas"/>' : ""}${bold ? "<w:b/>" : ""}<w:sz w:val="${size}"/></w:rPr>${T(t)}</w:r>`;
const para = (inner, { style = null, align = null, space = 80 } = {}) => `<w:p><w:pPr>${style ? `<w:pStyle w:val="${style}"/>` : ""}<w:spacing w:before="0" w:after="${space}"/>${align ? `<w:jc w:val="${align}"/>` : ""}</w:pPr>${inner}</w:p>`;
function imgPara(src, alt) {
  const p = path.resolve(DOCS, src);
  let b; try { b = fs.readFileSync(p); } catch { return para(run(`[缺失图片: ${src}]`)); }
  const ext = path.extname(p).slice(1).toLowerCase();
  let w = 900, h = 600;
  if (ext === "png") { w = b.readUInt32BE(16); h = b.readUInt32BE(20); }
  const maxW = 560; if (w > maxW) { h = Math.round(h * maxW / w); w = maxW; }
  const name = `img${media.length + 1}.${ext}`; media.push([name, b]);
  const rid = `rId${rels.length + 1}`; rels.push([rid, name]);
  return `<w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0"><wp:extent cx="${emu(w)}" cy="${emu(h)}"/><wp:docPr id="${media.length}" name="${name}"/><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic><pic:nvPicPr><pic:cNvPr id="${media.length}" name="${name}"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="${rid}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="${emu(w)}" cy="${emu(h)}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>`;
}
function table(rows) {
  const cols = Math.max(...rows.map((r) => r.length));
  const width = Math.floor(9600 / cols);
  const body = rows.map((r, i) => `<w:tr>${Array.from({ length: cols }, (_, j) => {
    const cell = r[j] || "";
    const m = cell.match(/!\[([^\]]*)\]\(<([^>]+)>\)/);
    const inner = m ? imgPara(m[2], m[1]) : para(run(cell.replace(/[*`]/g, ""), { bold: i === 0, size: 18 }), { space: 40 });
    return `<w:tc><w:tcPr><w:tcW w:w="${width}" w:type="dxa"/>${i === 0 ? '<w:shd w:val="clear" w:fill="F2F2F2"/>' : ""}</w:tcPr>${inner}</w:tc>`;
  }).join("")}</w:tr>`).join("");
  return `<w:tbl><w:tblPr><w:tblW w:w="0" w:type="auto"/><w:tblBorders>${["top", "left", "bottom", "right", "insideH", "insideV"].map((s) => `<w:${s} w:val="single" w:sz="4" w:color="999999"/>`).join("")}</w:tblBorders></w:tblPr>${body}</w:tbl>${para("")}`;
}

function convert(md, all) {
  const lines = md.split(/\r?\n/); const out = []; let i = 0, code = false, buf = [], tbl = [];
  const flush = () => { if (!tbl.length) return; const rows = tbl.filter((r) => !/^\|[\s\-:|]+\|$/.test(r)).map((r) => r.replace(/^\||\|$/g, "").split(/(?<!\\)\|/).map((c) => c.trim())); out.push(table(rows)); tbl = []; };
  for (; i < lines.length; i++) {
    const l = lines[i];
    if (l.startsWith("```")) { if (code) { out.push(para(buf.map((x) => run(x, { mono: true, size: 17 })).join("<w:r><w:br/></w:r>"), { space: 60 })); buf = []; code = false; } else code = true; continue; }
    if (code) { buf.push(l); continue; }
    if (/^\|.*\|$/.test(l.trim())) { tbl.push(l.trim()); continue; }
    if (tbl.length) flush();
    if (/^#\s/.test(l)) { out.push(para(run(l.slice(2), { bold: true, size: 36 }), { style: "Heading1", space: 160 })); continue; }
    if (/^##\s/.test(l)) { out.push(para(run(l.slice(3), { bold: true, size: 30 }), { style: "Heading2", space: 120 })); continue; }
    if (/^###\s/.test(l)) { out.push(para(run(l.slice(4), { bold: true, size: 26 }), { style: "Heading3", space: 100 })); continue; }
    if (/^####\s/.test(l)) { out.push(para(run(l.slice(5), { bold: true, size: 23 }), { style: "Heading4", space: 80 })); continue; }
    const im = l.match(/!\[([^\]]*)\]\(<([^>]+)>\)/);
    if (im) { out.push(imgPara(im[2], im[1])); continue; }
    if (/^>\s?/.test(l)) { out.push(para(run(l.replace(/^>\s?/, "").replace(/[*`]/g, ""), { size: 19 }), { space: 40 })); continue; }
    if (/^\s*[-*]\s+/.test(l)) { out.push(para(run("• " + l.replace(/^\s*[-*]\s+/, "").replace(/[*`]/g, ""), { size: 20 }), { space: 30 })); continue; }
    if (/^\s*\d+\.\s+/.test(l)) { out.push(para(run(l.replace(/^\s*/, "").replace(/[*`]/g, ""), { size: 20 }), { space: 30 })); continue; }
    if (!l.trim() || l.trim() === "---") continue;
    out.push(para(run(l.replace(/[*`]/g, "").replace(/^\s+/, ""), { size: 20 }), { space: 60 }));
  }
  if (tbl.length) flush();
  return out.join("");
}

const files = fs.readdirSync(DOCS).filter((f) => /^0[1-4]-.*\.md$/.test(f)).sort();
const fname = "递点-规约合集.docx";
rels = []; media = [];
let body = "";
for (const f of files) {
  body += para(run(f.replace(/\.md$/, ""), { bold: true, size: 40 }), { style: "Heading1", space: 200 });
  body += convert(fs.readFileSync(path.join(DOCS, f), "utf8"));
}
const sect = `<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr>`;
const doc = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><w:body>${body}${sect}</w:body></w:document>`;
const styles = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="Segoe UI" w:eastAsia="Microsoft YaHei" w:hAnsi="Segoe UI"/><w:sz w:val="21"/></w:rPr></w:rPrDefault></w:docDefaults><w:style w:type="paragraph" w:styleId="Heading1"><w:pPr><w:outlineLvl w:val="0"/></w:pPr></w:style><w:style w:type="paragraph" w:styleId="Heading2"><w:pPr><w:outlineLvl w:val="1"/></w:pPr></w:style><w:style w:type="paragraph" w:styleId="Heading3"><w:pPr><w:outlineLvl w:val="2"/></w:pPr></w:style><w:style w:type="paragraph" w:styleId="Heading4"><w:pPr><w:outlineLvl w:val="3"/></w:pPr></w:style></w:styles>`;
const ct = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Default Extension="png" ContentType="image/png"/><Default Extension="jpg" ContentType="image/jpeg"/><Default Extension="jpeg" ContentType="image/jpeg"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/><Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/></Types>`;
const rootRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>`;
const docRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">${rels.map(([id, n]) => `<Relationship Id="${id}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/${n}"/>`).join("")}<Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>`;
const files2 = [["[Content_Types].xml", ct], ["_rels/.rels", rootRels], ["word/document.xml", doc], ["word/styles.xml", styles], ["word/_rels/document.xml.rels", docRels], ...media.map(([n, b]) => [`word/media/${n}`, b])];
fs.writeFileSync(path.join(OUT, fname), zip(files2));
console.log("wrote", fname, "media", media.length);
