import fs from 'node:fs/promises'
import path from 'node:path'
import crypto from 'node:crypto'
import { fileURLToPath } from 'node:url'
import { createRequire } from 'node:module'

const root = path.dirname(fileURLToPath(import.meta.url))
const esbuild = createRequire(import.meta.url)(process.env.YUANYIN_ESBUILD_PACKAGE || 'esbuild')
const output = process.argv[2] || path.resolve(root, '../../app/src/main/assets/tongue-motion')
const names = ['calibration.json', 'background.png', 'normal.png', 'recording.png']
const buffers = await Promise.all(names.map(name => fs.readFile(path.join(root, 'assets', name))))
const digest = crypto.createHash('sha256')
buffers.forEach(buffer => digest.update(buffer))
const templateVersion = `psd-900-${digest.digest('hex').slice(0, 16)}`
const references = JSON.parse(await fs.readFile(path.join(root, 'assets/references.json'), 'utf8'))
if (Object.values(references).some(reference => reference.template_version !== templateVersion)) throw new Error('Reference/template mismatch')
const resources = {
  calibration: JSON.parse(buffers[0].toString()), templateVersion, references,
  images: Object.fromEntries(['background', 'normal', 'recording'].map((name, index) => [name, `data:image/png;base64,${buffers[index + 1].toString('base64')}`])),
}
const built = await esbuild.build({ entryPoints: [path.join(root, 'source/mobileViewer.ts')], bundle: true, format: 'iife', target: 'chrome100', minify: true, write: false, metafile: true })
const script = built.outputFiles[0].text.replace(/<\/script/gi, '<\\/script')
const html = `<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,user-scalable=no"><meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; connect-src 'none'; object-src 'none'; base-uri 'none'"><style>
*{box-sizing:border-box}html,body{margin:0;height:100%;background:#f8faf9;color:#263b36;font-family:sans-serif;overflow:hidden}.panes{height:100%;display:flex;gap:12px;padding:8px}.pane{flex:1;min-width:0;display:flex;flex-direction:column;position:relative}h2{font-size:clamp(14px,2.6vw,23px);font-weight:600;text-align:center;margin:5px 0 8px}canvas{display:block;width:100%;height:calc(100% - 38px);object-fit:contain;background:#f3f1ed;border-radius:6px}.empty{position:absolute;inset:38px 0 0;display:flex;align-items:center;justify-content:center;text-align:center;background:#f3f1eddc;font-size:clamp(12px,2vw,18px);padding:12px}.empty[hidden]{display:none}
</style></head><body><div class="panes"><section class="pane"><h2>正常参考舌运动</h2><canvas id="normal" aria-label="正常参考完整舌体动画"></canvas></section><section class="pane"><h2>本次录音舌运动</h2><canvas id="patient" aria-label="本次录音完整舌体动画"></canvas><div id="empty" class="empty">录音后显示本次舌运动</div></section></div><script>window.tongueResources=${JSON.stringify(resources).replaceAll('<', '\\u003c')};${script}</script></body></html>`
await fs.mkdir(output, { recursive: true })
await fs.writeFile(path.join(output, 'index.html'), html)
const inputs = {}
for (const name of ['source/mobileViewer.ts', 'source/psdDrawing.ts', 'source/tpsSolver.ts', 'source/trajectory.ts', ...names.map(name => `assets/${name}`), 'assets/references.json']) {
  inputs[name] = crypto.createHash('sha256').update(await fs.readFile(path.join(root, name))).digest('hex')
}
await fs.writeFile(path.join(output, 'viewer-manifest.json'), JSON.stringify({ templateVersion, esbuildVersion: esbuild.version, inputs, htmlSha256: crypto.createHash('sha256').update(html).digest('hex') }, null, 2))
console.log(JSON.stringify({ templateVersion, htmlBytes: Buffer.byteLength(html), runtimeImports: Object.values(built.metafile.outputs).flatMap(item => item.imports) }))
