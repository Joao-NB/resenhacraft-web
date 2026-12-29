import http from "node:http";
import path from "node:path";
import { stat, realpath } from "node:fs/promises";
import { createReadStream } from "node:fs";
import { fileURLToPath } from "node:url";

const root = fileURLToPath(new URL("./public/", import.meta.url));
const rootReal = await realpath(root);
const argv = process.argv.slice(2);
const portArg = argv.indexOf("--port");
const port = Number(portArg >= 0 ? argv[portArg + 1] : process.env.PORT || 5173);
const host = "127.0.0.1";
if (!Number.isInteger(port) || port < 1 || port > 65535) {
  console.error("Porta invalida. Use npm run dev -- --port 5174");
  process.exit(1);
}
const types = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".png": "image/png", ".webp": "image/webp", ".jpg": "image/jpeg",
  ".svg": "image/svg+xml", ".ico": "image/x-icon", ".ttf": "font/ttf",
  ".zip": "application/zip", ".mp4": "video/mp4", ".webm": "video/webm",
  ".txt": "text/plain; charset=utf-8"
};
function send(res, status, message) {
  res.writeHead(status, { "Content-Type": "text/plain; charset=utf-8" });
  res.end(message);
}
function withinRoot(target) {
  const rel = path.relative(rootReal, target);
  return rel === "" || (!rel.startsWith(".." + path.sep) && rel !== ".." && !path.isAbsolute(rel));
}
const server = http.createServer(async (req, res) => {
  if (req.method !== "GET" && req.method !== "HEAD") {
    res.setHeader("Allow", "GET, HEAD");
    return send(res, 405, "Metodo nao permitido.");
  }
  let pathname;
  try { pathname = decodeURIComponent(new URL(req.url, "http://localhost").pathname); }
  catch { return send(res, 400, "URL invalida."); }
  if (pathname.includes("\\") || pathname.includes("\0")) return send(res, 400, "URL invalida.");
  let target = path.resolve(root, "." + (pathname === "/" ? "/index.html" : pathname));
  if (!withinRoot(target)) return send(res, 403, "Acesso negado.");
  try {
    target = await realpath(target);
    if (!withinRoot(target)) return send(res, 403, "Acesso negado.");
    const info = await stat(target);
    if (!info.isFile()) return send(res, 404, "Arquivo nao encontrado.");
    const headers = {
      "Content-Type": types[path.extname(target).toLowerCase()] || "application/octet-stream",
      "Accept-Ranges": "bytes",
      "Cache-Control": "no-cache",
      "X-Content-Type-Options": "nosniff"
    };
    if (path.extname(target).toLowerCase() === ".zip") headers["Content-Disposition"] = 'attachment; filename="' + path.basename(target).replaceAll('"', "") + '"';
    let start = 0, end = info.size - 1, status = 200;
    if (req.headers.range) {
      const match = /^bytes=(\d*)-(\d*)$/.exec(req.headers.range);
      if (!match || (!match[1] && !match[2]) || info.size === 0) {
        res.writeHead(416, { "Content-Range": "bytes */" + info.size }); return res.end();
      }
      if (match[1]) { start = Number(match[1]); end = match[2] ? Math.min(Number(match[2]), end) : end; }
      else { start = Math.max(0, info.size - Number(match[2])); }
      if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || start > end || start >= info.size) {
        res.writeHead(416, { "Content-Range": "bytes */" + info.size }); return res.end();
      }
      status = 206; headers["Content-Range"] = "bytes " + start + "-" + end + "/" + info.size;
    }
    headers["Content-Length"] = Math.max(0, end - start + 1);
    res.writeHead(status, headers);
    if (req.method === "HEAD" || info.size === 0) return res.end();
    const stream = createReadStream(target, { start, end });
    stream.on("error", () => res.destroy());
    res.on("close", () => stream.destroy());
    stream.pipe(res);
  } catch (error) {
    if (!res.headersSent) return send(res, error.code === "ENOENT" ? 404 : 500, error.code === "ENOENT" ? "Arquivo nao encontrado." : "Erro no servidor.");
    res.destroy();
  }
});
server.on("error", error => {
  if (error.code === "EADDRINUSE") console.error("Porta " + port + " ocupada. Tente npm run dev -- --port 5174");
  else console.error(error.message);
  process.exitCode = 1;
});
server.listen(port, host, () => {
  console.log("\n  RESENHACRAFT WEB");
  console.log("  Abra no seu navegador: http://" + host + ":" + port + "/");
  console.log("  Mantenha este terminal aberto. Ctrl+C encerra.\n");
});

