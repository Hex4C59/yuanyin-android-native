import { drawObservationContent, OBSERVATION_WIDTH, OBSERVATION_HEIGHT, type DisplaySeries, type TongueLayerCanvasSet } from './psdDrawing'
import { prepareTongueLayer, transferTrajectoryToTemplate, rebaseTransferredFramesToTemplate, resampleAndSmoothTrajectoryFrames, type Calibration } from './tpsSolver'
import { alignPatientToNormal, type Trajectory } from './trajectory'

type Series = { frames: Trajectory; duration_ms: number }
type Motion = { schema_version: number; template_version: string; reference: Series; recording?: Series; data_source: string }
type Resources = { calibration: Calibration; templateVersion: string; images: Record<string, string>; references: Record<string, Motion> }
declare global {
  interface Window {
    tongueResources: Resources
    TongueViewer: { load: (input: { vowel: string; motion?: Motion }) => void; seek: (milliseconds: number) => void; status: () => { ready: boolean; error: string | null; frames: number } }
  }
}

const resources = window.tongueResources
const calibration = resources.calibration
let background: HTMLImageElement
let layers: Record<string, TongueLayerCanvasSet>
let active: { reference: Series; recording?: Series } | null = null
let prepared: Partial<Record<'normal' | 'patient', DisplaySeries>> = {}
let currentTime = 0
let pending: { vowel: string; motion?: Motion } | null = null
let ready = false
let error: string | null = null
let renderedFrames = 0

function image(source: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const result = new Image()
    result.onload = () => resolve(result)
    result.onerror = () => reject(new Error('舌体素材加载失败'))
    result.src = source
  })
}

function series(group: 'normal' | 'patient', frames: Trajectory): DisplaySeries {
  const smooth = resampleAndSmoothTrajectoryFrames(frames, frames.length)
  const transferred = transferTrajectoryToTemplate(smooth, calibration.surface_points)
  return { group, frames: smooth, transferredFrames: rebaseTransferredFramesToTemplate(transferred.frames, calibration.surface_points), preRendered: false, preRenderedFrameCount: smooth.length }
}

function draw() {
  if (!ready || !active) return
  for (const group of ['normal', 'patient'] as const) {
    const canvas = document.getElementById(group) as HTMLCanvasElement
    const data = group === 'normal' ? active.reference : active.recording
    const points = prepared[group]
    const frame = data && points ? Math.round(Math.min(currentTime / data.duration_ms, 1) * (points.frames.length - 1)) : 0
    const result = drawObservationContent({ mode: 'observation', group, calibration, backgroundImage: background, tongueLayer: data ? layers[group] : null, series: points ?? null, currentFrame: frame }, canvas.getContext('2d')!)
    if (result.error) error = result.error
  }
  document.getElementById('empty')!.hidden = Boolean(active.recording)
  renderedFrames++
}

window.TongueViewer = {
  load(input) {
    pending = input
    if (!ready) return
    try {
      const motion = input.motion ?? resources.references[input.vowel]
      if (!motion || motion.schema_version !== 1 || motion.template_version !== resources.templateVersion) throw new Error('舌体模板与结果版本不一致')
      if (input.motion && motion.data_source !== 'inference') throw new Error('本次结果不是录音推理数据')
      active = motion
      prepared = { normal: series('normal', motion.reference.frames) }
      if (motion.recording) prepared.patient = series('patient', alignPatientToNormal(motion.reference.frames, motion.recording.frames).frames)
      currentTime = 0
      error = null
      draw()
    } catch (caught) {
      error = caught instanceof Error ? caught.message : String(caught)
    }
  },
  seek(milliseconds) { currentTime = Math.max(0, Number(milliseconds) || 0); draw() },
  status() { return { ready, error, frames: renderedFrames } },
}

Promise.all([image(resources.images.background), image(resources.images.normal), image(resources.images.recording)])
  .then(([bg, normal, recording]) => {
    background = bg
    layers = { normal: prepareTongueLayer(normal, null, calibration.roi), patient: prepareTongueLayer(recording, null, calibration.roi) }
    for (const group of ['normal', 'patient']) {
      const canvas = document.getElementById(group) as HTMLCanvasElement
      canvas.width = OBSERVATION_WIDTH
      canvas.height = OBSERVATION_HEIGHT
    }
    ready = true
    window.TongueViewer.load(pending ?? { vowel: 'a' })
  }).catch((caught) => { error = String(caught) })
