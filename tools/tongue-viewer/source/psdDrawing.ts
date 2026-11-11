/** PSD 舌头对比画布的纯绘制逻辑（无 React 依赖，便于单元测试）。 */

import {
  buildFrameWarp,
  createViewPoint,
  viewRoi,
  type Calibration,
  type Point2D,
  type ViewState,
  type WarpMesh,
} from './tpsSolver'
import type { Trajectory } from './trajectory'

export const IMAGE_WIDTH = 900
export const IMAGE_HEIGHT = 900
export const SOURCE_WIDTH = 900
export const SOURCE_HEIGHT = 900
export const TONGUE_LAYER_OPACITY = 0.88
export const TONGUE_COMPARISON_LAYER_OPACITY = 0.48
export const OBSERVATION_TONGUE_LAYER_OPACITY = 0.98
export const OBSERVATION_BACKGROUND_COLOR = '#f3f1ed'
/** 两个观察面板共同使用的 PSD 900 坐标裁剪范围。 */
export const OBSERVATION_VIEWPORT = Object.freeze({ left: 290, top: 315, right: 715, bottom: 650 })
export const OBSERVATION_WIDTH = 900
export const OBSERVATION_HEIGHT = Math.round(
  OBSERVATION_WIDTH * (OBSERVATION_VIEWPORT.bottom - OBSERVATION_VIEWPORT.top)
  / (OBSERVATION_VIEWPORT.right - OBSERVATION_VIEWPORT.left),
)
const TONGUE_OUTLINE_STYLE = {
  normal: { color: '#00b86b', radius: 4 },
  patient: { color: '#e6345a', radius: 2 },
} as const
const TONGUE_BOTTOM_EDGE_CLEANUP_ROWS = 8
const VIDEO_HAVE_CURRENT_DATA = 2

/** 聚合绘制单个舌头图层所需的源画布和合成目标。 */
export type TongueLayerCanvasSet = {
  sourceCanvas: HTMLCanvasElement
  compositeCanvas: HTMLCanvasElement
  compositeContext: CanvasRenderingContext2D
  comparisonCanvas: HTMLCanvasElement
  comparisonContext: CanvasRenderingContext2D
  silhouetteCanvas: HTMLCanvasElement
  silhouetteContext: CanvasRenderingContext2D
}

/** 标识正常参考或患者轨迹及其对应图层。 */
export type SeriesGroup = 'normal' | 'patient'

/** 描述画布当前可绘制的一组轨迹或预渲染视频。 */
export type DisplaySeries = {
  group: SeriesGroup
  frames: Trajectory
  transferredFrames: Trajectory
  preRendered: boolean
  preRenderedFrameCount: number
  video?: HTMLVideoElement | null
}

/** 标定编辑器中当前选中的动态点或舌根跟随点。 */
export type CalibrationPointSelection = { kind: 'surface' | 'follower' | 'collision'; index: number }

/** 描述一次 PSD 舌头画布绘制所需的资源、视图和交互状态。 */
export type PsdStageProps = {
  mode?: 'stage'
  calibration: Calibration
  backgroundImage: HTMLImageElement | null
  tongueLayers: Partial<Record<SeriesGroup, TongueLayerCanvasSet>>
  tongueLayerVisibility: Record<SeriesGroup, boolean>
  view: ViewState
  activeSeries: DisplaySeries[]
  currentFrames: Record<SeriesGroup, number>
  playbackMode: 'exclusive' | 'simultaneous'
  activeGroup: SeriesGroup
  preRenderedVideos: Record<SeriesGroup | 'comparison', { current: HTMLVideoElement | null }>
  preRenderedCalibrationMatchesProject: boolean
  mediaRevision: number
  tpsControlPointsVisible: boolean
  surfaceCalibrationEditing: boolean
  selectedCalibrationPoint: CalibrationPointSelection | null
  onSelectCalibrationPoint: (selection: CalibrationPointSelection | null) => void
  onChangeCalibrationPoint: (selection: CalibrationPointSelection, point: Point2D) => void
}

/** 描述单组只读舌运动观察画布所需的实时 TPS 资源。 */
export type PsdObservationProps = {
  mode: 'observation'
  group: SeriesGroup
  calibration: Calibration
  backgroundImage: HTMLImageElement | null
  tongueLayer: TongueLayerCanvasSet | null
  series: DisplaySeries | null
  currentFrame: number
}

export type PsdCanvasProps = PsdStageProps | PsdObservationProps

/**
 * 选择当前舞台可直接绘制的预渲染视频；视图变换后继续使用实时 TPS。
 *
 * @param props 当前舞台的标定、播放模式、视图和视频引用。
 * @returns 可直接绘制的视频；标定编辑、媒体错误或非原生 ROI 时返回 `null`。
 */
export function preRenderedVideoForStage(props: PsdStageProps): HTMLVideoElement | null {
  if (!props.calibration || !props.preRenderedCalibrationMatchesProject) return null
  const videoKey = props.playbackMode === 'simultaneous' ? 'comparison' : props.activeGroup
  const video = props.preRenderedVideos[videoKey].current
  if (
    !video
    || props.surfaceCalibrationEditing
    || video.error
    || video.readyState < VIDEO_HAVE_CURRENT_DATA
    || video.videoWidth <= 0
  ) return null
  const roi = viewRoi(props.calibration, props.view)
  const sourceRoi = props.calibration.roi
  const usesNativeRoi = (
    Math.abs(roi.left - sourceRoi[0]) < 1e-6
    && Math.abs(roi.top - sourceRoi[1]) < 1e-6
    && Math.abs(roi.right - sourceRoi[2]) < 1e-6
    && Math.abs(roi.bottom - sourceRoi[3]) < 1e-6
  )
  return usesNativeRoi ? video : null
}

function drawTriangle(
  targetContext: CanvasRenderingContext2D,
  source: HTMLCanvasElement,
  sourcePoints: [number, number][],
  targetPoints: [number, number][],
): void {
  const [sourceFirst, sourceSecond, sourceThird] = sourcePoints
  const [targetFirst, targetSecond, targetThird] = targetPoints
  const denominator =
    (sourceSecond[0] - sourceFirst[0]) * (sourceThird[1] - sourceFirst[1]) - (sourceThird[0] - sourceFirst[0]) * (sourceSecond[1] - sourceFirst[1])
  if (Math.abs(denominator) < 1e-9) return
  const a = ((targetSecond[0] - targetFirst[0]) * (sourceThird[1] - sourceFirst[1]) - (targetThird[0] - targetFirst[0]) * (sourceSecond[1] - sourceFirst[1])) / denominator
  const b = ((targetThird[0] - targetFirst[0]) * (sourceSecond[0] - sourceFirst[0]) - (targetSecond[0] - targetFirst[0]) * (sourceThird[0] - sourceFirst[0])) / denominator
  const c = targetFirst[0] - a * sourceFirst[0] - b * sourceFirst[1]
  const d = ((targetSecond[1] - targetFirst[1]) * (sourceThird[1] - sourceFirst[1]) - (targetThird[1] - targetFirst[1]) * (sourceSecond[1] - sourceFirst[1])) / denominator
  const e = ((targetThird[1] - targetFirst[1]) * (sourceSecond[0] - sourceFirst[0]) - (targetSecond[1] - targetFirst[1]) * (sourceThird[0] - sourceFirst[0])) / denominator
  const f = targetFirst[1] - d * sourceFirst[0] - e * sourceFirst[1]
  const centerX = (targetFirst[0] + targetSecond[0] + targetThird[0]) / 3
  const centerY = (targetFirst[1] + targetSecond[1] + targetThird[1]) / 3
  const expandedTargetPoints = targetPoints.map(([pointX, pointY]) => {
    const deltaX = pointX - centerX
    const deltaY = pointY - centerY
    const distance = Math.hypot(deltaX, deltaY)
    const expansion = distance > 0 ? 0.8 / distance : 0
    return [pointX + deltaX * expansion, pointY + deltaY * expansion] as [number, number]
  })
  targetContext.save()
  targetContext.beginPath()
  targetContext.moveTo(expandedTargetPoints[0][0], expandedTargetPoints[0][1])
  targetContext.lineTo(expandedTargetPoints[1][0], expandedTargetPoints[1][1])
  targetContext.lineTo(expandedTargetPoints[2][0], expandedTargetPoints[2][1])
  targetContext.closePath()
  targetContext.clip()
  targetContext.transform(a, d, b, e, c, f)
  targetContext.drawImage(source, 0, 0)
  targetContext.restore()
}

function prepareWarpedTongueLayer(
  layer: TongueLayerCanvasSet,
  warp: { mesh: WarpMesh },
  calibration: Calibration,
  view: ViewState,
): void {
  layer.compositeContext.clearRect(0, 0, SOURCE_WIDTH, SOURCE_HEIGHT)
  for (const triangle of warp.mesh.triangles) {
    drawTriangle(layer.compositeContext, layer.sourceCanvas, triangle.source, triangle.target)
  }
  const oralCavity = calibration.oral_cavity
  if (oralCavity?.upper_boundary.length) {
    const viewPoint = createViewPoint(calibration, view)
    const boundary = oralCavity.upper_boundary.map(([x, y]) => viewPoint([x, y + Number(oralCavity.alpha_clearance)]))
    layer.compositeContext.save()
    layer.compositeContext.globalCompositeOperation = 'destination-out'
    layer.compositeContext.beginPath()
    layer.compositeContext.moveTo(boundary[0][0], 0)
    layer.compositeContext.lineTo(boundary.at(-1)![0], 0)
    for (let index = boundary.length - 1; index >= 0; index -= 1) {
      layer.compositeContext.lineTo(boundary[index][0], boundary[index][1])
    }
    layer.compositeContext.closePath()
    layer.compositeContext.fill()
    layer.compositeContext.restore()
  }
}

function cleanTongueBottomEdge(
  layer: TongueLayerCanvasSet,
  roi: { left: number; top: number; right: number; bottom: number },
): { displayCanvas: HTMLCanvasElement; bottomRows: Int32Array; left: number; top: number; height: number } {
  layer.comparisonContext.clearRect(0, 0, SOURCE_WIDTH, SOURCE_HEIGHT)
  layer.comparisonContext.drawImage(layer.compositeCanvas, 0, 0)
  const left = Math.floor(roi.left)
  const top = Math.floor(roi.top)
  const width = Math.ceil(roi.right) - left
  const height = Math.ceil(roi.bottom) - top
  const imageData = layer.comparisonContext.getImageData(left, top, width, height)
  const bottomRows = new Int32Array(width).fill(-1)
  for (let columnIndex = 0; columnIndex < width; columnIndex += 1) {
    let bottomRow = -1
    for (let rowIndex = height - 1; rowIndex >= 0; rowIndex -= 1) {
      if (imageData.data[(rowIndex * width + columnIndex) * 4 + 3] >= 16) {
        bottomRow = rowIndex
        break
      }
    }
    bottomRows[columnIndex] = bottomRow
    const donorRow = bottomRow - TONGUE_BOTTOM_EDGE_CLEANUP_ROWS - 1
    if (donorRow < 0) continue
    const donorOffset = (donorRow * width + columnIndex) * 4
    for (let rowIndex = Math.max(bottomRow - TONGUE_BOTTOM_EDGE_CLEANUP_ROWS + 1, 0); rowIndex <= bottomRow; rowIndex += 1) {
      const edgeOffset = (rowIndex * width + columnIndex) * 4
      if (imageData.data[edgeOffset + 3] < 16) continue
      imageData.data[edgeOffset] = imageData.data[donorOffset]
      imageData.data[edgeOffset + 1] = imageData.data[donorOffset + 1]
      imageData.data[edgeOffset + 2] = imageData.data[donorOffset + 2]
    }
  }
  layer.comparisonContext.putImageData(imageData, left, top)
  return { displayCanvas: layer.comparisonCanvas, bottomRows, left, top, height }
}

function drawPreparedTongueLayer(
  context: CanvasRenderingContext2D,
  layer: TongueLayerCanvasSet,
  group: SeriesGroup,
  simultaneous: boolean,
  roi: ReturnType<typeof viewRoi>,
): void {
  let displayCanvas = layer.compositeCanvas
  if (simultaneous) {
    const cleaned = cleanTongueBottomEdge(layer, roi)
    displayCanvas = cleaned.displayCanvas
    const { bottomRows, left, top, height } = cleaned
    const outline = TONGUE_OUTLINE_STYLE[group]
    layer.silhouetteContext.clearRect(0, 0, SOURCE_WIDTH, SOURCE_HEIGHT)
    for (let offsetY = -outline.radius; offsetY <= 0; offsetY += 1) {
      for (let offsetX = -outline.radius; offsetX <= outline.radius; offsetX += 1) {
        if (offsetX * offsetX + offsetY * offsetY > outline.radius * outline.radius) continue
        layer.silhouetteContext.drawImage(displayCanvas, offsetX, offsetY)
      }
    }
    layer.silhouetteContext.globalCompositeOperation = 'source-in'
    layer.silhouetteContext.fillStyle = outline.color
    layer.silhouetteContext.fillRect(0, 0, SOURCE_WIDTH, SOURCE_HEIGHT)
    layer.silhouetteContext.globalCompositeOperation = 'destination-out'
    layer.silhouetteContext.drawImage(displayCanvas, 0, 0)
    bottomRows.forEach((bottomRow, columnIndex) => {
      if (bottomRow < 0) return
      layer.silhouetteContext.fillRect(
        left + columnIndex,
        top + Math.max(bottomRow - outline.radius, 0),
        1,
        height,
      )
    })
    layer.silhouetteContext.globalCompositeOperation = 'source-over'
    context.save()
    context.globalAlpha = 0.96
    context.drawImage(layer.silhouetteCanvas, 0, 0)
    context.restore()
  }
  context.save()
  context.globalAlpha = simultaneous ? TONGUE_COMPARISON_LAYER_OPACITY : TONGUE_LAYER_OPACITY
  context.drawImage(displayCanvas, 0, 0)
  context.restore()
}

function observationView(calibration: Calibration): ViewState {
  return {
    origin: { x: calibration.roi[0], y: calibration.roi[1] },
    trajectoryScale: 1,
    widthScale: 1,
    heightScale: 1,
  }
}

/**
 * 绘制固定裁剪范围内的一组实时 TPS 舌头，不使用视频或交互调试层。
 *
 * @param props 单组观察资源和当前帧。
 * @param context 接收观察画面的二维画布上下文。
 * @returns 是否使用恒等回退，以及绘制期间捕获的错误消息。
 */
export function drawObservationContent(
  props: PsdObservationProps,
  context: CanvasRenderingContext2D,
): { usedIdentityFallback: boolean; error: string | null } {
  let usedIdentityFallback = false
  let error: string | null = null
  try {
    const viewport = OBSERVATION_VIEWPORT
    const width = viewport.right - viewport.left
    context.resetTransform()
    context.clearRect(0, 0, OBSERVATION_WIDTH, OBSERVATION_HEIGHT)
    context.fillStyle = OBSERVATION_BACKGROUND_COLOR
    context.fillRect(0, 0, OBSERVATION_WIDTH, OBSERVATION_HEIGHT)
    const scale = OBSERVATION_WIDTH / width
    context.scale(scale, scale)
    context.translate(-viewport.left, -viewport.top)

    if (props.backgroundImage) {
      context.save()
      context.globalAlpha = 1
      context.drawImage(props.backgroundImage, 0, 0, SOURCE_WIDTH, SOURCE_HEIGHT)
      context.restore()
    }

    if (props.tongueLayer && props.series?.transferredFrames.length) {
      const frameIndex = Math.min(Math.max(props.currentFrame, 0), props.series.transferredFrames.length - 1)
      const view = observationView(props.calibration)
      const warp = buildFrameWarp({
        calibration: props.calibration,
        surfacePoints: props.series.transferredFrames[frameIndex].map((point) => [point.x, point.y]),
        view,
      })
      usedIdentityFallback = warp.usedIdentityFallback
      prepareWarpedTongueLayer(props.tongueLayer, warp, props.calibration, view)
      context.save()
      context.globalAlpha = OBSERVATION_TONGUE_LAYER_OPACITY
      context.drawImage(props.tongueLayer.compositeCanvas, 0, 0)
      context.restore()
    }
  } catch (caught) {
    error = caught instanceof Error ? caught.message : String(caught)
  }
  return { usedIdentityFallback, error }
}

function drawControlPointOverlay(
  context: CanvasRenderingContext2D,
  calibration: Calibration,
  view: ViewState,
  surfaceCalibrationEditing: boolean,
  selectedCalibrationPoint: CalibrationPointSelection | null,
): void {
  if (!surfaceCalibrationEditing) return
  const viewPoint = createViewPoint(calibration, view)
  const surfacePoints = calibration.surface_points.map(viewPoint)
  const followerPoints = (calibration.follower_points || []).map((follower) => viewPoint(follower.point))
  const anatomicalPoints = [...followerPoints].reverse().concat(surfacePoints)
  context.save()
  context.lineJoin = 'round'
  context.lineCap = 'round'
  context.beginPath()
  anatomicalPoints.forEach(([displayX, displayY], pointIndex) => {
    if (pointIndex === 0) context.moveTo(displayX, displayY)
    else context.lineTo(displayX, displayY)
  })
  context.lineWidth = 7
  context.strokeStyle = 'rgb(255 255 255 / 92%)'
  context.stroke()
  context.lineWidth = 3
  context.strokeStyle = '#9a4d00'
  context.stroke()

  const drawPoint = ([displayX, displayY]: Point2D, label: string, selected: boolean, color: string) => {
    context.beginPath()
    context.arc(displayX, displayY, selected ? 11 : 9, 0, Math.PI * 2)
    context.fillStyle = selected ? '#ffd000' : color
    context.fill()
    context.lineWidth = 3
    context.strokeStyle = '#fff'
    context.stroke()
    context.fillStyle = '#20140a'
    context.font = '800 12px sans-serif'
    context.textAlign = 'center'
    context.textBaseline = 'middle'
    context.fillText(label, displayX, displayY + 0.5)
  }
  surfacePoints.forEach((point, pointIndex) => drawPoint(
    point,
    `D${pointIndex}`,
    selectedCalibrationPoint?.kind === 'surface' && selectedCalibrationPoint.index === pointIndex,
    '#ff7a00',
  ))
  followerPoints.forEach((point, pointIndex) => drawPoint(
    point,
    `R${pointIndex}`,
    selectedCalibrationPoint?.kind === 'follower' && selectedCalibrationPoint.index === pointIndex,
    '#00a8b5',
  ))
  const collisionBoundary = calibration.oral_cavity?.upper_boundary.map(viewPoint) ?? []
  if (collisionBoundary.length) {
    context.beginPath()
    collisionBoundary.forEach(([x, y], index) => index === 0 ? context.moveTo(x, y) : context.lineTo(x, y))
    context.strokeStyle = '#00a8b5'
    context.setLineDash([6, 4])
    context.lineWidth = 2
    context.stroke()
    context.setLineDash([])
    collisionBoundary.forEach((point, pointIndex) => drawPoint(
      point,
      `C${pointIndex}`,
      selectedCalibrationPoint?.kind === 'collision' && selectedCalibrationPoint.index === pointIndex,
      '#00a8b5',
    ))
  }
  context.restore()
}

function drawTpsControlPointSet(
  context: CanvasRenderingContext2D,
  calibration: Calibration,
  warp: ReturnType<typeof buildFrameWarp>,
  group: SeriesGroup,
  drawFixedPoints: boolean,
): void {
  if (!warp?.currentControlPoints) return
  const surfacePointCount = calibration.surface_points.length
  const followerPointCount = (calibration.follower_points || []).length
  const fixedPointStart = surfacePointCount + followerPointCount
  const groupColor = group === 'normal' ? '#00b96b' : '#ff3b30'
  const followerColor = group === 'normal' ? '#007a49' : '#b5211c'

  warp.currentControlPoints.forEach((point, pointIndex) => {
    const isFixedPoint = pointIndex >= fixedPointStart
    if (isFixedPoint && !drawFixedPoints) return
    const pointX = Number(point[0])
    const pointY = Number(point[1])
    if (!Number.isFinite(pointX) || !Number.isFinite(pointY)) return
    let pointColor = groupColor
    let pointLabel: string
    let pointRadius = 6
    if (pointIndex < surfacePointCount) {
      pointLabel = `${group === 'normal' ? 'N' : 'P'}-D${pointIndex}`
    } else if (!isFixedPoint) {
      pointColor = followerColor
      pointRadius = 5
      pointLabel = `${group === 'normal' ? 'N' : 'P'}-R${pointIndex - surfacePointCount}`
    } else {
      pointColor = '#ffd000'
      pointRadius = 5
      pointLabel = `X${pointIndex - fixedPointStart}`
    }
    context.beginPath()
    context.arc(pointX, pointY, pointRadius, 0, Math.PI * 2)
    context.fillStyle = pointColor
    context.fill()
    context.lineWidth = 2
    context.strokeStyle = '#fff'
    context.stroke()
    context.font = '800 11px ui-monospace, monospace'
    context.textAlign = 'left'
    context.textBaseline = 'middle'
    context.lineWidth = 3
    context.strokeStyle = 'rgb(0 0 0 / 72%)'
    context.strokeText(pointLabel, pointX + pointRadius + 3, pointY)
    context.fillStyle = '#fff'
    context.fillText(pointLabel, pointX + pointRadius + 3, pointY)
  })
}

/**
 * 在指定 2D context 上绘制 PSD 背景、TPS 舌头图层和交互叠加层。
 *
 * @param props 当前绘制资源、可见性、帧索引和标定交互状态。
 * @param context 接收完整舞台内容的二维画布上下文。
 * @returns 是否回退到恒等变换，以及绘制期间捕获的错误消息。
 */
export function drawStageContent(props: PsdStageProps, context: CanvasRenderingContext2D): { usedIdentityFallback: boolean; error: string | null } {
  let usedIdentityFallback = false
  let error: string | null = null
  try {
    const preRenderedVideo = preRenderedVideoForStage(props)
    context.resetTransform()
    context.clearRect(0, 0, IMAGE_WIDTH, IMAGE_HEIGHT)
    context.scale(IMAGE_WIDTH / SOURCE_WIDTH, IMAGE_HEIGHT / SOURCE_HEIGHT)
    if (props.backgroundImage) context.drawImage(props.backgroundImage, 0, 0, SOURCE_WIDTH, SOURCE_HEIGHT)
    const roi = viewRoi(props.calibration, props.view)
    const groupWarps: Partial<Record<SeriesGroup, ReturnType<typeof buildFrameWarp>>> = {}
    const warpForGroup = (group: SeriesGroup) => {
      const series = props.activeSeries.find((candidate) => candidate.group === group)
      if (!series?.transferredFrames.length) return null
      const frameIndex = Math.min(props.currentFrames[group], series.transferredFrames.length - 1)
      const warp = buildFrameWarp({
        calibration: props.calibration,
        surfacePoints: series.transferredFrames[frameIndex].map((point) => [point.x, point.y]),
        view: props.view,
      })
      groupWarps[group] = warp
      if (warp.usedIdentityFallback) usedIdentityFallback = true
      return warp
    }
    if (preRenderedVideo) {
      context.drawImage(preRenderedVideo, 0, 0, SOURCE_WIDTH, SOURCE_HEIGHT)
      if (props.tpsControlPointsVisible) {
        let fixedPointsDrawn = false
        for (const group of ['normal', 'patient'] as SeriesGroup[]) {
          if (!props.tongueLayerVisibility[group]) continue
          const warp = warpForGroup(group)
          if (!warp) continue
          drawTpsControlPointSet(context, props.calibration, warp, group, !fixedPointsDrawn)
          fixedPointsDrawn = true
        }
      }
      return { usedIdentityFallback, error }
    }

    const preparedLayers: Partial<Record<SeriesGroup, TongueLayerCanvasSet>> = {}
    for (const group of ['normal', 'patient'] as SeriesGroup[]) {
      if (!props.tongueLayerVisibility[group]) continue
      const layer = props.tongueLayers[group]
      if (!layer) continue
      const warp = warpForGroup(group)
      if (warp) {
        prepareWarpedTongueLayer(layer, warp, props.calibration, props.view)
        preparedLayers[group] = layer
      }
    }
    for (const group of ['normal', 'patient'] as SeriesGroup[]) {
      const layer = preparedLayers[group]
      if (layer) drawPreparedTongueLayer(context, layer, group, props.playbackMode === 'simultaneous', roi)
    }
    drawControlPointOverlay(context, props.calibration, props.view, props.surfaceCalibrationEditing, props.selectedCalibrationPoint)
    if (props.tpsControlPointsVisible) {
      let fixedPointsDrawn = false
      for (const group of ['normal', 'patient'] as SeriesGroup[]) {
        const warp = groupWarps[group]
        if (!warp) continue
        drawTpsControlPointSet(context, props.calibration, warp, group, !fixedPointsDrawn)
        fixedPointsDrawn = true
      }
    }
  } catch (caught) {
    error = caught instanceof Error ? caught.message : String(caught)
  }
  return { usedIdentityFallback, error }
}
