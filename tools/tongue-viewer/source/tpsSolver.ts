/** 浏览器端 TPS 几何逻辑（从 legacy 页 tps_tongue_browser.mjs 移植为 TS）。 */

export type Point2D = [number, number]
/** 表示一帧中按舌面顺序排列的对象坐标点。 */
export type TrajectoryFrame = { x: number; y: number }[]

export const DEFAULT_BROWSER_TPS_OPTIONS = Object.freeze({
  tangentialGain: 0.5,
  normalGain: 0.5,
  minimumNormalDisplacement: [0, 0, 0, 0, 0, 0, 0, 0, 0],
  maximumNormalDisplacement: [36, 44, 52, 58, 60, 58, 52, 44, 36],
  maximumTangentialDisplacement: [12, 24, 34, 40, 40, 40, 34, 24, 12],
  regularization: 1e-5,
  minimumJacobianDeterminant: 0.05,
  jacobianGridSize: 13,
  gridColumns: 28,
  gridRows: 40,
})

/** 描述浏览器 TPS 迁移、折叠检测和网格密度的可覆盖选项。 */
export type TpsOptions = Partial<typeof DEFAULT_BROWSER_TPS_OPTIONS>

const TPS_SCALE_CANDIDATES = [1, 0.85, 0.7, 0.55, 0.4, 0.25, 0.1, 0]

/** 描述舌头 ROI、表面点、跟随点和固定区域的标定数据。 */
export type Calibration = {
  roi: [number, number, number, number]
  surface_points: Point2D[]
  follower_points?: { point: Point2D; driver_indices: number[]; driver_weights: number[]; displacement_scale: number }[]
  fixed_points?: Point2D[]
  fixed_surface_indices?: number[]
  fixed_edge?: { polyline_points: Point2D[]; core_radius: number; feather_radius: number }
  fixed_regions?: { polygon_points: Point2D[]; feather_radius: number }[]
  oral_cavity?: { upper_boundary: Point2D[]; surface_clearance: number; alpha_clearance: number }
}

/** 描述原图坐标到显示画布坐标的平移和缩放状态。 */
export type ViewState = { origin: { x: number; y: number }; trajectoryScale: number; widthScale: number; heightScale: number }

/**
 * 校验并复制轨迹帧，要求固定点数、有限坐标且 x 严格递增。
 *
 * @param frames 待校验的非空轨迹帧数组。
 * @param pointCount 每帧要求的点数，默认为九个。
 * @returns 坐标已转换为数字的新轨迹帧数组。
 * @throws {Error} 帧为空、点数错误、坐标非有限或点序错误时抛出。
 */
export function validateTrajectoryFrames(frames: TrajectoryFrame[], pointCount = 9): TrajectoryFrame[] {
  if (!Array.isArray(frames) || frames.length === 0) throw new Error('Trajectory does not contain any frames.')
  return frames.map((frame, frameIndex) => {
    if (!Array.isArray(frame) || frame.length !== pointCount) {
      throw new Error(`Trajectory frame ${frameIndex} must contain ${pointCount} points.`)
    }
    const copiedPoints = frame.map((point, pointIndex) => {
      const x = Number(point.x)
      const y = Number(point.y)
      if (!Number.isFinite(x) || !Number.isFinite(y)) {
        throw new Error(`Trajectory point ${pointIndex} contains a non-finite coordinate.`)
      }
      return { x, y }
    })
    for (let pointIndex = 1; pointIndex < copiedPoints.length; pointIndex += 1) {
      if (copiedPoints[pointIndex].x <= copiedPoints[pointIndex - 1].x) {
        throw new Error('Tongue points must remain ordered from point 0 through the final point.')
      }
    }
    return copiedPoints
  })
}

export const TRAINING_TREND_SMOOTHING_PASSES = 8

/**
 * 线性重采样到目标帧数，并执行指定遍数的二项式时间平滑。
 *
 * @param frames 待重采样的有效非空轨迹。
 * @param targetFrameCount 至少为二的整数目标帧数。
 * @param smoothingPassCount 非负整数平滑遍数，训练趋势默认八遍。
 * @returns 保持首末帧的重采样轨迹副本。
 * @throws {Error} 轨迹或帧数参数不符合要求时抛出。
 */
export function resampleAndSmoothTrajectoryFrames(
  frames: TrajectoryFrame[],
  targetFrameCount: number,
  smoothingPassCount = TRAINING_TREND_SMOOTHING_PASSES,
): TrajectoryFrame[] {
  const sourceFrames = validateTrajectoryFrames(frames)
  const resolvedTargetFrameCount = Number(targetFrameCount)
  if (!Number.isInteger(resolvedTargetFrameCount) || resolvedTargetFrameCount < 2) {
    throw new Error('Timeline target frame count must be an integer of at least two.')
  }
  if (!Number.isInteger(smoothingPassCount) || smoothingPassCount < 0) {
    throw new Error('Timeline smoothing pass count must be a non-negative integer.')
  }
  const resampledFrames = Array.from({ length: resolvedTargetFrameCount }, (_, targetFrameIndex) => {
    const targetProgress = targetFrameIndex / (resolvedTargetFrameCount - 1)
    const sourcePosition = targetProgress * (sourceFrames.length - 1)
    const leftFrameIndex = Math.floor(sourcePosition)
    const rightFrameIndex = Math.min(leftFrameIndex + 1, sourceFrames.length - 1)
    const interpolationProgress = sourcePosition - leftFrameIndex
    return sourceFrames[leftFrameIndex].map((leftPoint, pointIndex) => {
      const rightPoint = sourceFrames[rightFrameIndex][pointIndex]
      return {
        x: leftPoint.x + (rightPoint.x - leftPoint.x) * interpolationProgress,
        y: leftPoint.y + (rightPoint.y - leftPoint.y) * interpolationProgress,
      }
    })
  })
  let smoothedFrames = resampledFrames
  for (let passIndex = 0; passIndex < smoothingPassCount; passIndex += 1) {
    smoothedFrames = applyTemporalBinomialSmoothing(smoothedFrames)
  }
  smoothedFrames[0] = resampledFrames[0].map((point) => ({ ...point }))
  const lastResampled = resampledFrames.at(-1)!
  smoothedFrames.at(-1)!.forEach((point, pointIndex) => {
    point.x = lastResampled[pointIndex].x
    point.y = lastResampled[pointIndex].y
  })
  return validateTrajectoryFrames(smoothedFrames)
}

function applyTemporalBinomialSmoothing(frames: TrajectoryFrame[]): TrajectoryFrame[] {
  const kernelWeights = [1, 4, 6, 4, 1]
  const kernelWeightTotal = 16
  return frames.map((frame, frameIndex) =>
    frame.map((_, pointIndex) => {
      const smoothedPoint = { x: 0, y: 0 }
      for (let kernelIndex = 0; kernelIndex < kernelWeights.length; kernelIndex += 1) {
        const sourceFrameIndex = clamp(frameIndex + kernelIndex - 2, 0, frames.length - 1)
        const sourcePoint = frames[sourceFrameIndex][pointIndex]
        const normalizedWeight = kernelWeights[kernelIndex] / kernelWeightTotal
        smoothedPoint.x += sourcePoint.x * normalizedWeight
        smoothedPoint.y += sourcePoint.y * normalizedWeight
      }
      return smoothedPoint
    }),
  )
}

/**
 * 按首帧最左点把患者轨迹平移到正常轨迹坐标系。
 *
 * @param normalFrames 提供目标锚点的正常轨迹。
 * @param patientFrames 待平移的患者轨迹。
 * @returns 平移量及平移后的患者轨迹副本。
 * @throws {Error} 任一轨迹未通过帧结构校验时抛出。
 */
export function alignPatientToNormal(
  normalFrames: TrajectoryFrame[],
  patientFrames: TrajectoryFrame[],
): { offset: { x: number; y: number }; frames: TrajectoryFrame[] } {
  const normal = validateTrajectoryFrames(normalFrames)
  const patient = validateTrajectoryFrames(patientFrames)
  const normalLeftPoint = findLeftmostPoint(normal[0])
  const patientLeftPoint = findLeftmostPoint(patient[0])
  const offset = { x: normalLeftPoint.x - patientLeftPoint.x, y: normalLeftPoint.y - patientLeftPoint.y }
  return {
    offset,
    frames: patient.map((frame) => frame.map((point) => ({ x: point.x + offset.x, y: point.y + offset.y }))),
  }
}

/**
 * 将源轨迹的切向和法向相对运动迁移到解剖模板并限制位移。
 *
 * @param frames 提供相对运动的源轨迹。
 * @param templatePoints 接收运动的解剖模板点。
 * @param options 切向/法向增益及逐点位移限制。
 * @returns 迁移轨迹、基线、弧长缩放和裁剪统计。
 * @throws {Error} 轨迹、模板或位移限制无效时抛出。
 */
export function transferTrajectoryToTemplate(
  frames: TrajectoryFrame[],
  templatePoints: Point2D[],
  options: TpsOptions = {},
): {
  frames: TrajectoryFrame[]
  baseline: TrajectoryFrame
  sourceArcLength: number
  templateArcLength: number
  arcLengthScale: number
  quality: { tangentialClipCount: number; normalClipCount: number }
} {
  const validatedFrames = validateTrajectoryFrames(frames)
  const template = validatePointArray(templatePoints, templatePoints.length, 'template')
  const transferOptions = { ...DEFAULT_BROWSER_TPS_OPTIONS, ...options }
  const minimumNormal = validateLimitArray(transferOptions.minimumNormalDisplacement, 'minimum normal')
  const maximumNormal = validateLimitArray(transferOptions.maximumNormalDisplacement, 'maximum normal')
  const maximumTangential = validateLimitArray(transferOptions.maximumTangentialDisplacement, 'maximum tangential')
  if (maximumNormal.some((value, index) => value < minimumNormal[index])) {
    throw new Error('Maximum normal displacement must not be below minimum clearance.')
  }
  const pointCount = template.length
  const sourceBaseline = frameToArray(medianFrame(validatedFrames))
  const sourceFrames = validatedFrames.map(frameToArray)
  const sourceTangentsAndNormals = curveTangentFrames(sourceBaseline)
  const templateTangentsAndNormals = curveTangentFrames(template)
  const sourceArcLength = visibleCurveLength(sourceBaseline)
  const templateArcLength = visibleCurveLength(template)
  const arcLengthScale = templateArcLength / Math.max(sourceArcLength, 1e-6)
  const relativeMotion = sourceFrames.map((frame) =>
    frame.map((point, index) => [point[0] - sourceBaseline[index][0], point[1] - sourceBaseline[index][1]] as Point2D),
  )
  const rawTangential = relativeMotion.map((frame) =>
    frame.map((motion, pointIndex) =>
      arcLengthScale * Number(transferOptions.tangentialGain) * dot(motion, sourceTangentsAndNormals.tangents[pointIndex]),
    ),
  )
  const tangentialDisplacement = rawTangential.map((frame) =>
    frame.map((value, pointIndex) => clamp(value, -maximumTangential[pointIndex], maximumTangential[pointIndex])),
  )
  const rawNormal = relativeMotion.map((frame) =>
    frame.map((motion, pointIndex) =>
      arcLengthScale * Number(transferOptions.normalGain) * dot(motion, sourceTangentsAndNormals.normals[pointIndex]),
    ),
  )
  const minimumRawNormal = Array.from({ length: pointCount }, (_, pointIndex) => Math.min(...rawNormal.map((frame) => frame[pointIndex])))
  const shiftedNormal = rawNormal.map((frame) =>
    frame.map((value, pointIndex) => value - minimumRawNormal[pointIndex] + minimumNormal[pointIndex]),
  )
  const normalDisplacement = shiftedNormal.map((frame) =>
    frame.map((value, pointIndex) => clamp(value, minimumNormal[pointIndex], maximumNormal[pointIndex])),
  )
  const transferredFrames = normalDisplacement.map((normalFrame, frameIndex) =>
    normalFrame.map((normalValue, pointIndex) => {
      const tangent = templateTangentsAndNormals.tangents[pointIndex]
      const normal = templateTangentsAndNormals.normals[pointIndex]
      const templatePoint = template[pointIndex]
      return {
        x: templatePoint[0] + tangentialDisplacement[frameIndex][pointIndex] * tangent[0] + normalValue * normal[0],
        y: templatePoint[1] + tangentialDisplacement[frameIndex][pointIndex] * tangent[1] + normalValue * normal[1],
      }
    }),
  )
  return {
    frames: transferredFrames,
    baseline: arrayToFrame(sourceBaseline),
    sourceArcLength,
    templateArcLength,
    arcLengthScale,
    quality: {
      tangentialClipCount: countClips(rawTangential, tangentialDisplacement),
      normalClipCount: countClips(shiftedNormal, normalDisplacement),
    },
  }
}

/**
 * 平移迁移序列，使第 0 帧与共享模板逐点重合。
 *
 * @param frames 待平移的非空迁移轨迹。
 * @param templatePoints 第 0 帧应对齐的共享模板。
 * @returns 保留逐帧相对位移、以模板为首帧的轨迹。
 * @throws {Error} 轨迹或模板包含无效坐标时抛出。
 */
export function rebaseTransferredFramesToTemplate(frames: TrajectoryFrame[], templatePoints: Point2D[]): TrajectoryFrame[] {
  const transferredFrames = validateFinitePointFrames(frames, 'transferred surface')
  const template = validatePointArray(templatePoints, templatePoints.length, 'template')
  const initialFrame = frameToArray(transferredFrames[0])
  const rebasedFrames = transferredFrames.map((frame) =>
    frame.map((point, pointIndex) => ({
      x: template[pointIndex][0] + point.x - initialFrame[pointIndex][0],
      y: template[pointIndex][1] + point.y - initialFrame[pointIndex][1],
    })),
  )
  rebasedFrames[0] = template.map(([x, y]) => ({ x, y }))
  return rebasedFrames
}

/**
 * 按表面点、跟随点、固定点的顺序组装 TPS 静止控制点。
 *
 * @param calibration 提供静止标定点的标定数据。
 * @returns 可直接用于 TPS 拟合的控制点副本。
 * @throws {Error} 表面点或固定点坐标无效时抛出。
 */
export function buildRestControlPoints(calibration: Calibration): Point2D[] {
  const surfacePoints = validatePointArray(calibration.surface_points, calibration.surface_points.length, 'surface')
  const followerPoints = (calibration.follower_points || []).map((follower) => [
    Number(follower.point[0]),
    Number(follower.point[1]),
  ] as Point2D)
  const fixedPoints = validatePointArray(calibration.fixed_points ?? [], (calibration.fixed_points ?? []).length, 'fixed')
  return surfacePoints.concat(followerPoints, fixedPoints)
}

/**
 * 根据当前表面点和跟随关系组装 TPS 目标控制点。
 *
 * @param calibration 定义固定点、跟随点及其驱动关系的标定数据。
 * @param currentSurfacePoints 当前帧的表面控制点。
 * @returns 表面点、跟随点和固定点组成的目标控制点数组。
 * @throws {Error} 点坐标或跟随关系无效时抛出。
 */
export function buildCurrentControlPoints(calibration: Calibration, currentSurfacePoints: Point2D[]): Point2D[] {
  const surfacePoints = validatePointArray(currentSurfacePoints, calibration.surface_points.length, 'current surface')
  const restSurfacePoints = validatePointArray(calibration.surface_points, calibration.surface_points.length, 'surface')
  const oralCavity = calibration.oral_cavity
  if (oralCavity) {
    const boundary = validatePointArray(oralCavity.upper_boundary, oralCavity.upper_boundary.length, 'oral cavity boundary')
    const clearance = Number(oralCavity.surface_clearance)
    if (boundary.length < 2 || !Number.isFinite(clearance) || clearance < 0) throw new Error('Oral cavity constraint is invalid.')
    surfacePoints.forEach((point) => {
      const ceiling = interpolateOrderedBoundaryY(boundary, point[0])
      point[1] = Math.max(point[1], ceiling + clearance)
    })
  }
  for (const fixedSurfaceIndex of calibration.fixed_surface_indices || []) {
    surfacePoints[Number(fixedSurfaceIndex)] = restSurfacePoints[Number(fixedSurfaceIndex)].slice() as Point2D
  }
  const surfaceDisplacement = surfacePoints.map((point, index) => [
    point[0] - restSurfacePoints[index][0],
    point[1] - restSurfacePoints[index][1],
  ] as Point2D)
  const drivenSurfacePointDisplacements = new Map<number, Point2D>(
    surfaceDisplacement.map((displacement, surfacePointIndex) => [surfacePointIndex, displacement]),
  )
  const followerPoints = (calibration.follower_points || []).map((follower) => {
    const weightedDisplacement = follower.driver_indices.reduce(
      (sum, driverIndex, weightIndex) => {
        const driverDisplacement = drivenSurfacePointDisplacements.get(Number(driverIndex))
        if (!driverDisplacement) throw new Error(`Follower references an unknown surface point ${driverIndex}.`)
        const weight = Number(follower.driver_weights[weightIndex])
        sum[0] += weight * driverDisplacement[0]
        sum[1] += weight * driverDisplacement[1]
        return sum
      },
      [0, 0] as Point2D,
    )
    return [
      Number(follower.point[0]) + Number(follower.displacement_scale) * weightedDisplacement[0],
      Number(follower.point[1]) + Number(follower.displacement_scale) * weightedDisplacement[1],
    ] as Point2D
  })
  return surfacePoints.concat(followerPoints, validatePointArray(calibration.fixed_points ?? [], (calibration.fixed_points ?? []).length, 'fixed'))
}

function interpolateOrderedBoundaryY(boundary: Point2D[], sourceX: number): number {
  if (sourceX <= boundary[0][0]) return boundary[0][1]
  if (sourceX >= boundary[boundary.length - 1][0]) return boundary[boundary.length - 1][1]
  for (let index = 1; index < boundary.length; index += 1) {
    if (sourceX > boundary[index][0]) continue
    const previous = boundary[index - 1]
    const next = boundary[index]
    const progress = (sourceX - previous[0]) / Math.max(next[0] - previous[0], 1e-9)
    return previous[1] + (next[1] - previous[1]) * progress
  }
  return boundary[boundary.length - 1][1]
}

/**
 * 把固定边缘和固定区域标定栅格化为 ROI 内的透明度权重。
 *
 * @param calibration 提供 ROI、固定边缘和固定多边形的标定数据。
 * @returns ROI 尺寸以及逐像素固定权重数组。
 * @throws {Error} ROI、折线、多边形或羽化参数无效时抛出。
 */
export function buildFixedEdgeMaskAlpha(calibration: Calibration): { width: number; height: number; alpha: Float32Array } {
  const roi = calibration.roi
  if (!Array.isArray(roi) || roi.length !== 4) throw new Error('Fixed-edge masking requires a four-value ROI.')
  const width = Number(roi[2]) - Number(roi[0])
  const height = Number(roi[3]) - Number(roi[1])
  if (!Number.isInteger(width) || !Number.isInteger(height) || width <= 0 || height <= 0) {
    throw new Error('Fixed-edge masking requires a positive integer ROI size.')
  }
  const alpha = new Float32Array(width * height)
  const fixedEdge = calibration.fixed_edge
  let fixedEdgeDefinition: { polylinePoints: Point2D[]; coreRadius: number; featherRadius: number } | null = null
  if (fixedEdge) {
    const polylinePoints = validatePointArray(fixedEdge.polyline_points, fixedEdge.polyline_points.length, 'fixed edge polyline')
    if (polylinePoints.length < 2) throw new Error('Fixed edge polyline must contain at least two points.')
    const coreRadius = Number(fixedEdge.core_radius)
    const featherRadius = Number(fixedEdge.feather_radius)
    if (!Number.isFinite(coreRadius) || coreRadius < 0) throw new Error('Fixed edge core radius must be non-negative.')
    if (!Number.isFinite(featherRadius) || featherRadius <= 0) throw new Error('Fixed edge feather radius must be positive.')
    fixedEdgeDefinition = { polylinePoints, coreRadius, featherRadius }
  }
  const fixedRegions = (calibration.fixed_regions || []).map((fixedRegion) => {
    const polygonPoints = validatePointArray(fixedRegion.polygon_points, fixedRegion.polygon_points.length, 'fixed region polygon')
    if (polygonPoints.length < 3) throw new Error('Fixed region polygon must contain at least three points.')
    const featherRadius = Number(fixedRegion.feather_radius)
    if (!Number.isFinite(featherRadius) || featherRadius <= 0) throw new Error('Fixed region feather radius must be positive.')
    return { polygonPoints, featherRadius }
  })
  for (let localY = 0; localY < height; localY += 1) {
    const sourceY = Number(roi[1]) + localY
    for (let localX = 0; localX < width; localX += 1) {
      const sourceX = Number(roi[0]) + localX
      let fixedWeight = 0
      if (fixedEdgeDefinition) {
        const distanceToEdge = Math.sqrt(distanceToPolylineSquared(sourceX, sourceY, fixedEdgeDefinition.polylinePoints, false))
        const transitionProgress = clamp((distanceToEdge - fixedEdgeDefinition.coreRadius) / fixedEdgeDefinition.featherRadius, 0, 1)
        fixedWeight = smoothFixedWeight(transitionProgress)
      }
      for (const fixedRegion of fixedRegions) {
        const regionWeight = isPointInsidePolygon(sourceX, sourceY, fixedRegion.polygonPoints)
          ? 1
          : smoothFixedWeight(
              clamp(Math.sqrt(distanceToPolylineSquared(sourceX, sourceY, fixedRegion.polygonPoints, true)) / fixedRegion.featherRadius, 0, 1),
            )
        fixedWeight = Math.max(fixedWeight, regionWeight)
      }
      alpha[localY * width + localX] = fixedWeight
    }
  }
  return { width, height, alpha }
}

export const TONGUE_BOTTOM_FEATHER_RADIUS = 24
export const TONGUE_BOTTOM_EDGE_TOLERANCE = 12

/**
 * 将每个有效列的舌头底边羽化到对齐的背景图像中。
 *
 * @param foreground 按行优先排列的 RGBA 前景像素。
 * @param background 与前景对齐、按行优先排列的 RGBA 背景像素。
 * @param width 两个像素缓冲区共同使用的宽度。
 * @param height 两个像素缓冲区共同使用的高度。
 * @param featherRadius 以源图像像素计的底边过渡宽度。
 * @param bottomEdgeTolerance 允许羽化的列底边与全局底边之间的最大纵向距离。
 * @returns 新的 RGBA 像素缓冲区；不修改输入缓冲区。
 */
export function featherTongueBottomEdge(
  foreground: Uint8ClampedArray,
  background: Uint8ClampedArray,
  width: number,
  height: number,
  featherRadius = TONGUE_BOTTOM_FEATHER_RADIUS,
  bottomEdgeTolerance = TONGUE_BOTTOM_EDGE_TOLERANCE,
): Uint8ClampedArray {
  if (!Number.isInteger(width) || !Number.isInteger(height) || width <= 0 || height <= 0) {
    throw new Error('舌头底边羽化要求宽度和高度为正整数。')
  }
  if (foreground.length !== width * height * 4 || background.length !== foreground.length) {
    throw new Error('舌头底边羽化要求前景和背景使用对齐的 RGBA 像素缓冲区。')
  }
  if (!Number.isFinite(featherRadius) || featherRadius <= 0) {
    throw new Error('舌头底边羽化半径必须为正数。')
  }
  if (!Number.isFinite(bottomEdgeTolerance) || bottomEdgeTolerance < 0) {
    throw new Error('舌头底边纵向容差不得为负数。')
  }
  const result = new Uint8ClampedArray(foreground)
  let globalBottomRow = -1
  for (let rowIndex = height - 1; rowIndex >= 0 && globalBottomRow < 0; rowIndex -= 1) {
    for (let columnIndex = 0; columnIndex < width; columnIndex += 1) {
      if (foreground[(rowIndex * width + columnIndex) * 4 + 3] >= 16) {
        globalBottomRow = rowIndex
        break
      }
    }
  }
  if (globalBottomRow < 0) return result
  for (let columnIndex = 0; columnIndex < width; columnIndex += 1) {
    let bottomRow = -1
    for (let rowIndex = height - 1; rowIndex >= 0; rowIndex -= 1) {
      if (foreground[(rowIndex * width + columnIndex) * 4 + 3] >= 16) {
        bottomRow = rowIndex
        break
      }
    }
    if (bottomRow < 0) continue
    if (bottomRow < globalBottomRow - bottomEdgeTolerance) continue
    const firstRow = Math.max(bottomRow - featherRadius, 0)
    for (let rowIndex = firstRow; rowIndex <= bottomRow; rowIndex += 1) {
      const progress = Math.min(Math.max((bottomRow - rowIndex) / featherRadius, 0), 1)
      const weight = progress * progress * (3 - 2 * progress)
      const offset = (rowIndex * width + columnIndex) * 4
      for (let channelIndex = 0; channelIndex < 3; channelIndex += 1) {
        result[offset + channelIndex] = Math.round(
          foreground[offset + channelIndex] * weight
          + background[offset + channelIndex] * (1 - weight),
        )
      }
      result[offset + 3] = Math.round(foreground[offset + 3] * weight)
    }
  }
  return result
}

function distanceToPolylineSquared(sourceX: number, sourceY: number, points: Point2D[], closed: boolean): number {
  const segmentCount = closed ? points.length : points.length - 1
  let minimumSquaredDistance = Number.POSITIVE_INFINITY
  for (let pointIndex = 0; pointIndex < segmentCount; pointIndex += 1) {
    const firstPoint = points[pointIndex]
    const secondPoint = points[(pointIndex + 1) % points.length]
    const edgeX = secondPoint[0] - firstPoint[0]
    const edgeY = secondPoint[1] - firstPoint[1]
    const edgeLengthSquared = edgeX * edgeX + edgeY * edgeY
    const projection = clamp(((sourceX - firstPoint[0]) * edgeX + (sourceY - firstPoint[1]) * edgeY) / Math.max(edgeLengthSquared, 1e-12), 0, 1)
    const nearestX = firstPoint[0] + projection * edgeX
    const nearestY = firstPoint[1] + projection * edgeY
    const distanceX = sourceX - nearestX
    const distanceY = sourceY - nearestY
    minimumSquaredDistance = Math.min(minimumSquaredDistance, distanceX * distanceX + distanceY * distanceY)
  }
  return minimumSquaredDistance
}

function isPointInsidePolygon(sourceX: number, sourceY: number, polygonPoints: Point2D[]): boolean {
  let inside = false
  for (let currentIndex = 0, previousIndex = polygonPoints.length - 1; currentIndex < polygonPoints.length; previousIndex = currentIndex, currentIndex += 1) {
    const currentPoint = polygonPoints[currentIndex]
    const previousPoint = polygonPoints[previousIndex]
    const crossesHorizontalRay =
      currentPoint[1] > sourceY !== previousPoint[1] > sourceY &&
      sourceX < ((previousPoint[0] - currentPoint[0]) * (sourceY - currentPoint[1])) / (previousPoint[1] - currentPoint[1]) + currentPoint[0]
    if (crossesHorizontalRay) inside = !inside
  }
  return inside
}

function smoothFixedWeight(transitionProgress: number): number {
  const elasticProgress = Math.sqrt(transitionProgress)
  const dynamicWeight = elasticProgress * elasticProgress * (3 - 2 * elasticProgress)
  return 1 - dynamicWeight
}

/** 聚合 TPS 变形绘制所需的源图、固定区叠加和合成画布。 */
export type TongueLayerCanvasSet = {
  sourceCanvas: HTMLCanvasElement
  compositeCanvas: HTMLCanvasElement
  compositeContext: CanvasRenderingContext2D
  comparisonCanvas: HTMLCanvasElement
  comparisonContext: CanvasRenderingContext2D
  silhouetteCanvas: HTMLCanvasElement
  silhouetteContext: CanvasRenderingContext2D
}

/**
 * 从全图舌头图层提取 ROI，并准备连续变形所需的合成画布。
 *
 * @param image 已加载的全图舌头图层。
 * @param backgroundImage 原始视图使用的对齐背景；观察视图传 `null`，保留源 RGBA，不混入背景色或羽化底边。
 * @param roi 原始图像坐标系中的 `[left, top, right, bottom]`。
 * @returns 可供 TPS 网格绘制复用的画布集合。
 */
export function prepareTongueLayer(
  image: HTMLImageElement,
  backgroundImage: HTMLImageElement | null,
  roi: [number, number, number, number],
): TongueLayerCanvasSet {
  const sourceCanvas = document.createElement('canvas')
  sourceCanvas.width = roi[2] - roi[0]
  sourceCanvas.height = roi[3] - roi[1]
  const sourceContext = sourceCanvas.getContext('2d', { willReadFrequently: true })!
  sourceContext.drawImage(image, roi[0], roi[1], sourceCanvas.width, sourceCanvas.height, 0, 0, sourceCanvas.width, sourceCanvas.height)
  if (backgroundImage) {
    const sourceImageData = sourceContext.getImageData(0, 0, sourceCanvas.width, sourceCanvas.height)
    const backgroundCanvas = document.createElement('canvas')
    backgroundCanvas.width = sourceCanvas.width
    backgroundCanvas.height = sourceCanvas.height
    const backgroundContext = backgroundCanvas.getContext('2d', { willReadFrequently: true })!
    backgroundContext.drawImage(backgroundImage, roi[0], roi[1], sourceCanvas.width, sourceCanvas.height, 0, 0, sourceCanvas.width, sourceCanvas.height)
    const backgroundImageData = backgroundContext.getImageData(0, 0, sourceCanvas.width, sourceCanvas.height)
    sourceImageData.data.set(featherTongueBottomEdge(
      sourceImageData.data,
      backgroundImageData.data,
      sourceCanvas.width,
      sourceCanvas.height,
    ))
    sourceContext.putImageData(sourceImageData, 0, 0)
  }

  const compositeCanvas = document.createElement('canvas')
  compositeCanvas.width = image.naturalWidth || image.width
  compositeCanvas.height = image.naturalHeight || image.height
  const silhouetteCanvas = document.createElement('canvas')
  silhouetteCanvas.width = compositeCanvas.width
  silhouetteCanvas.height = compositeCanvas.height
  const comparisonCanvas = document.createElement('canvas')
  comparisonCanvas.width = compositeCanvas.width
  comparisonCanvas.height = compositeCanvas.height
  return {
    sourceCanvas,
    compositeCanvas,
    compositeContext: compositeCanvas.getContext('2d')!,
    comparisonCanvas,
    comparisonContext: comparisonCanvas.getContext('2d', { willReadFrequently: true })!,
    silhouetteCanvas,
    silhouetteContext: silhouetteCanvas.getContext('2d')!,
  }
}

/** 表示已拟合的二维薄板样条参数及单点/批量变换函数。 */
export type ThinPlateSpline = {
  normalizedControlPoints: Point2D[]
  radialWeights: number[][]
  affineWeights: number[][]
  coordinateCenter: Point2D
  coordinateScale: number
  transform: {
    (points: Point2D): Point2D
    (points: Point2D[]): Point2D[]
  }
}

/**
 * 拟合从源控制点到目标控制点的二维薄板样条。
 *
 * @param sourcePoints 变形前控制点，至少三个。
 * @param targetPoints 与源控制点逐项对应的目标控制点。
 * @param regularization 加到核矩阵对角线的正则化系数。
 * @returns 包含归一化参数、权重和坐标变换函数的 TPS。
 * @throws {Error} 控制点无效、数量不一致、少于三个或线性系统奇异时抛出。
 */
export function fitThinPlateSpline(sourcePoints: Point2D[], targetPoints: Point2D[], regularization = 0): ThinPlateSpline {
  const source = validatePointArray(sourcePoints, sourcePoints.length, 'source')
  const target = validatePointArray(targetPoints, targetPoints.length, 'target')
  if (source.length !== target.length) throw new Error('Source and target control points must have the same length.')
  if (source.length < 3) throw new Error('A TPS transform requires at least three control points.')
  const coordinateCenter = source.reduce(
    (sum, point) => [sum[0] + point[0] / source.length, sum[1] + point[1] / source.length] as Point2D,
    [0, 0] as Point2D,
  )
  const sourceExtent = extent(source)
  const targetExtent = extent(target)
  const coordinateScale = Math.max(sourceExtent.max, targetExtent.max, 1)
  const normalizedSource = source.map((point) => normalizePoint(point, coordinateCenter, coordinateScale))
  const normalizedTarget = target.map((point) => normalizePoint(point, coordinateCenter, coordinateScale))
  const controlCount = source.length
  const systemSize = controlCount + 3
  const systemMatrix = Array.from({ length: systemSize }, () => Array(systemSize).fill(0) as number[])
  const rightHandSide = Array.from({ length: systemSize }, () => [0, 0] as Point2D)
  for (let row = 0; row < controlCount; row += 1) {
    for (let column = 0; column < controlCount; column += 1) {
      systemMatrix[row][column] = thinPlateKernelSquaredDistance(squaredDistance(normalizedSource[row], normalizedSource[column]))
    }
    systemMatrix[row][row] += Number(regularization)
    systemMatrix[row][controlCount] = 1
    systemMatrix[row][controlCount + 1] = normalizedSource[row][0]
    systemMatrix[row][controlCount + 2] = normalizedSource[row][1]
    rightHandSide[row] = normalizedTarget[row].slice() as Point2D
  }
  for (let index = 0; index < controlCount; index += 1) {
    systemMatrix[controlCount][index] = 1
    systemMatrix[controlCount + 1][index] = normalizedSource[index][0]
    systemMatrix[controlCount + 2][index] = normalizedSource[index][1]
  }
  const solution = solveLinearSystem(systemMatrix, rightHandSide)
  const transform = ((points: Point2D | Point2D[]) => {
    const inputPoints = Array.isArray(points[0]) ? (points as Point2D[]) : [points as Point2D]
    const outputPoints = inputPoints.map((point) => {
      const normalizedPoint = normalizePoint(point, coordinateCenter, coordinateScale)
      const result = [0, 0] as Point2D
      for (let dimension = 0; dimension < 2; dimension += 1) {
        let value = affineValue(normalizedPoint, dimension, solution.slice(controlCount))
        for (let controlIndex = 0; controlIndex < controlCount; controlIndex += 1) {
          value += thinPlateKernelSquaredDistance(squaredDistance(normalizedPoint, normalizedSource[controlIndex])) * solution[controlIndex][dimension]
        }
        result[dimension] = value * coordinateScale + coordinateCenter[dimension]
      }
      return result as Point2D
    })
    return Array.isArray(points[0]) ? outputPoints : outputPoints[0]
  }) as {
    (points: Point2D): Point2D
    (points: Point2D[]): Point2D[]
  }
  return {
    normalizedControlPoints: normalizedSource,
    radialWeights: solution.slice(0, controlCount),
    affineWeights: solution.slice(controlCount),
    coordinateCenter,
    coordinateScale,
    transform,
  }
}

/**
 * 逐级缩放控制点位移，直到最小 Jacobian 行列式满足阈值。
 *
 * @param restControlPoints 变形前控制点。
 * @param requestedControlPoints 请求到达的目标控制点。
 * @param roi 用于采样 Jacobian 的显示区域。
 * @param options 正则化、Jacobian 阈值和采样密度选项。
 * @returns 安全变换、实际缩放和折叠状态；所有候选失败时返回恒等回退。
 * @throws {Error} 控制点或拟合参数无效时抛出。
 */
export function buildSafeTpsTransform(
  restControlPoints: Point2D[],
  requestedControlPoints: Point2D[],
  roi: { left: number; top: number; right: number; bottom: number },
  options: TpsOptions = {},
): {
  transform: ThinPlateSpline
  scale: number
  minimumJacobianDeterminant: number
  currentControlPoints: Point2D[]
  usedIdentityFallback: boolean
  foldedBack: boolean
} {
  const mergedOptions = { ...DEFAULT_BROWSER_TPS_OPTIONS, ...options }
  const rest = validatePointArray(restControlPoints, restControlPoints.length, 'rest')
  const requested = validatePointArray(requestedControlPoints, requestedControlPoints.length, 'requested')
  const displacement = requested.map((point, index) => [point[0] - rest[index][0], point[1] - rest[index][1]] as Point2D)
  let lastResult: { transform: ThinPlateSpline; scale: number; minimumJacobianDeterminant: number; currentControlPoints: Point2D[] } | null = null
  for (const scale of TPS_SCALE_CANDIDATES) {
    const candidateControlPoints = rest.map((restPoint, pointIndex) =>
      [restPoint[0] + displacement[pointIndex][0] * scale, restPoint[1] + displacement[pointIndex][1] * scale] as Point2D,
    )
    const transform = fitThinPlateSpline(rest, candidateControlPoints, Number(mergedOptions.regularization))
    const minimumJacobianDeterminant = estimateMinimumJacobianDeterminant(transform, roi, Number(mergedOptions.jacobianGridSize))
    lastResult = { transform, scale, minimumJacobianDeterminant, currentControlPoints: candidateControlPoints }
    if (Number.isFinite(minimumJacobianDeterminant) && minimumJacobianDeterminant >= Number(mergedOptions.minimumJacobianDeterminant)) {
      return { ...lastResult, usedIdentityFallback: false, foldedBack: scale < 1 }
    }
  }
  return { ...lastResult!, scale: 0, usedIdentityFallback: true, foldedBack: true }
}

/**
 * 在 ROI 规则网格上估算 TPS 变换的最小 Jacobian 行列式。
 *
 * @param transform 待检测的薄板样条变换。
 * @param roi 采样区域。
 * @param gridSize 每个方向的采样点数，至少为二。
 * @returns 所有网格单元中的最小估算行列式；无有限结果时返回负无穷。
 * @throws {Error} 网格尺寸小于二时抛出。
 */
export function estimateMinimumJacobianDeterminant(transform: ThinPlateSpline, roi: { left: number; top: number; right: number; bottom: number }, gridSize = 9): number {
  if (gridSize < 2) throw new Error('Jacobian grid size must be at least two.')
  const xValues = linspace(roi.left, roi.right - 1, gridSize)
  const yValues = linspace(roi.top, roi.bottom - 1, gridSize)
  let minimum = Number.POSITIVE_INFINITY
  for (let row = 0; row < gridSize - 1; row += 1) {
    for (let column = 0; column < gridSize - 1; column += 1) {
      const x = xValues[column]
      const y = yValues[row]
      const xStep = Math.max(xValues[column + 1] - x, 1e-8)
      const yStep = Math.max(yValues[row + 1] - y, 1e-8)
      const point = transform.transform([x, y])
      const xNeighbor = transform.transform([x + xStep, y])
      const yNeighbor = transform.transform([x, y + yStep])
      const derivativeX = [(xNeighbor[0] - point[0]) / xStep, (xNeighbor[1] - point[1]) / xStep]
      const derivativeY = [(yNeighbor[0] - point[0]) / yStep, (yNeighbor[1] - point[1]) / yStep]
      const determinant = derivativeX[0] * derivativeY[1] - derivativeX[1] * derivativeY[0]
      minimum = Math.min(minimum, determinant)
    }
  }
  return Number.isFinite(minimum) ? minimum : Number.NEGATIVE_INFINITY
}

/** 描述由规则节点拆分出的源三角形及其变形目标。 */
export type WarpMesh = {
  triangles: { source: Point2D[]; target: Point2D[] }[]
  nodes: { source: Point2D; target: Point2D }[]
}

/**
 * 在 ROI 中建立规则三角网格，并按 TPS 变换和固定区权重生成目标节点。
 *
 * @returns 可供逐三角形图像仿射绘制使用的网格。
 */
export function buildWarpMesh({
  roi,
  transform,
  viewPoint,
  fixedEdgeMask = null,
  gridColumns = DEFAULT_BROWSER_TPS_OPTIONS.gridColumns,
  gridRows = DEFAULT_BROWSER_TPS_OPTIONS.gridRows,
}: {
  roi: { left: number; top: number; right: number; bottom: number }
  transform: ThinPlateSpline
  viewPoint: (point: Point2D) => Point2D
  fixedEdgeMask?: { width: number; height: number; alpha: Float32Array } | null
  gridColumns?: number
  gridRows?: number
}): WarpMesh {
  const nodes: { source: Point2D; target: Point2D }[] = []
  for (let row = 0; row <= gridRows; row += 1) {
    const y = roi.top + ((roi.bottom - roi.top) * row) / gridRows
    for (let column = 0; column <= gridColumns; column += 1) {
      const x = roi.left + ((roi.right - roi.left) * column) / gridColumns
      const displayRestPoint = viewPoint([x, y])
      const transformedPoint = transform.transform(displayRestPoint)
      const fixedWeight = sampleFixedMaskWeight(fixedEdgeMask, x, y, roi)
      const dynamicWeight = 1 - fixedWeight
      const displayTargetPoint = [
        displayRestPoint[0] + (transformedPoint[0] - displayRestPoint[0]) * dynamicWeight,
        displayRestPoint[1] + (transformedPoint[1] - displayRestPoint[1]) * dynamicWeight,
      ] as Point2D
      nodes.push({ source: [x - roi.left, y - roi.top], target: displayTargetPoint })
    }
  }
  const nodeAt = (row: number, column: number) => nodes[row * (gridColumns + 1) + column]
  const triangles: { source: Point2D[]; target: Point2D[] }[] = []
  for (let row = 0; row < gridRows; row += 1) {
    for (let column = 0; column < gridColumns; column += 1) {
      const topLeft = nodeAt(row, column)
      const topRight = nodeAt(row, column + 1)
      const bottomRight = nodeAt(row + 1, column + 1)
      const bottomLeft = nodeAt(row + 1, column)
      triangles.push({ source: [topLeft.source, topRight.source, bottomRight.source], target: [topLeft.target, topRight.target, bottomRight.target] })
      triangles.push({ source: [topLeft.source, bottomRight.source, bottomLeft.source], target: [topLeft.target, bottomRight.target, bottomLeft.target] })
    }
  }
  return { triangles, nodes }
}

function sampleFixedMaskWeight(
  fixedEdgeMask: { width: number; height: number; alpha: Float32Array } | null,
  sourceX: number,
  sourceY: number,
  roi: { left: number; top: number; right: number; bottom: number },
): number {
  if (!fixedEdgeMask) return 0
  const localX = clamp(Math.round(sourceX - roi.left), 0, fixedEdgeMask.width - 1)
  const localY = clamp(Math.round(sourceY - roi.top), 0, fixedEdgeMask.height - 1)
  return fixedEdgeMask.alpha[localY * fixedEdgeMask.width + localX]
}

/**
 * 创建从标定图像坐标到显示画布坐标的转换函数。
 *
 * @param calibration 提供 ROI 原点的标定数据。
 * @param view 提供显示原点和横纵缩放。
 * @returns 接收一个图像坐标点并返回显示坐标点的函数。
 */
export function createViewPoint(calibration: Calibration, view: ViewState): (point: Point2D) => Point2D {
  const roi = calibration.roi
  const horizontalScale = Number(view.trajectoryScale) * Number(view.widthScale)
  const verticalScale = Number(view.trajectoryScale) * Number(view.heightScale)
  return (point) => [
    Number(view.origin.x) + (point[0] - roi[0]) * horizontalScale,
    Number(view.origin.y) + (point[1] - roi[1]) * verticalScale,
  ]
}

/**
 * 把标定 ROI 转换到当前显示坐标系。
 *
 * @param calibration 提供原始 ROI 的标定数据。
 * @param view 提供显示原点和横纵缩放。
 * @returns 显示坐标系中的矩形边界。
 */
export function viewRoi(calibration: Calibration, view: ViewState): { left: number; top: number; right: number; bottom: number } {
  const roi = calibration.roi
  const horizontalScale = Number(view.trajectoryScale) * Number(view.widthScale)
  const verticalScale = Number(view.trajectoryScale) * Number(view.heightScale)
  return {
    left: Number(view.origin.x),
    top: Number(view.origin.y),
    right: Number(view.origin.x) + (roi[2] - roi[0]) * horizontalScale,
    bottom: Number(view.origin.y) + (roi[3] - roi[1]) * verticalScale,
  }
}

/**
 * 为一帧表面点建立安全 TPS 变换、固定区掩码和显示网格。
 *
 * @returns 安全变换结果、变形网格、显示坐标转换函数及实际控制点。
 */
export function buildFrameWarp({
  calibration,
  surfacePoints,
  view,
  options = {},
}: {
  calibration: Calibration
  surfacePoints: Point2D[]
  view: ViewState
  options?: TpsOptions
}): ReturnType<typeof buildSafeTpsTransform> & {
  mesh: WarpMesh
  viewPoint: (point: Point2D) => Point2D
} {
  const mergedOptions = { ...DEFAULT_BROWSER_TPS_OPTIONS, ...options }
  const restControlPoints = buildRestControlPoints(calibration)
  const currentControlPoints = buildCurrentControlPoints(calibration, surfacePoints)
  const viewPoint = createViewPoint(calibration, view)
  const displayRestControls = restControlPoints.map(viewPoint)
  const displayCurrentControls = currentControlPoints.map(viewPoint)
  const safeTransform = buildSafeTpsTransform(displayRestControls, displayCurrentControls, viewRoi(calibration, view), mergedOptions)
  const fixedEdgeMask = buildFixedEdgeMaskAlpha(calibration)
  const mesh = buildWarpMesh({
    roi: { left: calibration.roi[0], top: calibration.roi[1], right: calibration.roi[2], bottom: calibration.roi[3] },
    transform: safeTransform.transform,
    viewPoint,
    fixedEdgeMask,
    gridColumns: mergedOptions.gridColumns,
    gridRows: mergedOptions.gridRows,
  })
  return { ...safeTransform, mesh, viewPoint, currentControlPoints: safeTransform.currentControlPoints }
}

function findLeftmostPoint(points: TrajectoryFrame): { x: number; y: number } {
  return points.reduce((leftmost, point) => (point.x < leftmost.x ? point : leftmost))
}

function validateFinitePointFrames(frames: TrajectoryFrame[], label: string): TrajectoryFrame[] {
  if (!Array.isArray(frames) || frames.length === 0) throw new Error(`${label} does not contain any frames.`)
  return frames.map((frame, frameIndex) =>
    validatePointArray(frame, frame.length, `${label} frame ${frameIndex}`).map(([x, y]) => ({ x, y })),
  )
}

function frameToArray(frame: TrajectoryFrame): Point2D[] {
  return frame.map((point) => [point.x, point.y])
}

function arrayToFrame(points: Point2D[]): TrajectoryFrame {
  return points.map((point) => ({ x: point[0], y: point[1] }))
}

function medianFrame(frames: TrajectoryFrame[]): TrajectoryFrame {
  return Array.from({ length: frames[0].length }, (_, pointIndex) => ({
    x: median(frames.map((frame) => frame[pointIndex].x)),
    y: median(frames.map((frame) => frame[pointIndex].y)),
  }))
}

function median(values: number[]): number {
  const sortedValues = [...values].sort((first, second) => first - second)
  const middle = Math.floor(sortedValues.length / 2)
  return sortedValues.length % 2 ? sortedValues[middle] : (sortedValues[middle - 1] + sortedValues[middle]) / 2
}

function curveTangentFrames(points: Point2D[]): { tangents: Point2D[]; normals: Point2D[] } {
  const pointArray = validatePointArray(points, points.length, 'curve')
  const differences = pointArray.map((point, index) => {
    if (index === 0) return subtract(pointArray[1], point)
    if (index === pointArray.length - 1) return subtract(point, pointArray[index - 1])
    return subtract(pointArray[index + 1], pointArray[index - 1])
  })
  const tangents = differences.map((difference) => {
    const length = Math.hypot(difference[0], difference[1])
    if (length <= 1e-8) throw new Error('Tongue template contains a degenerate tangent.')
    return [difference[0] / length, difference[1] / length] as Point2D
  })
  return { tangents, normals: tangents.map((tangent) => [-tangent[1], tangent[0]] as Point2D) }
}

function visibleCurveLength(points: Point2D[]): number {
  return points.slice(1).reduce((length, point, index) => length + Math.hypot(point[0] - points[index][0], point[1] - points[index][1]), 0)
}

function validatePointArray(points: Point2D[] | { x: number; y: number }[], expectedLength: number, label: string): Point2D[] {
  if (!Array.isArray(points) || points.length !== expectedLength) {
    throw new Error(`${label} points must contain ${expectedLength} points.`)
  }
  return points.map((point) => {
    const x = Number(Array.isArray(point) ? point[0] : point.x)
    const y = Number(Array.isArray(point) ? point[1] : point.y)
    if (!Number.isFinite(x) || !Number.isFinite(y)) throw new Error(`${label} points contain a non-finite coordinate.`)
    return [x, y] as Point2D
  })
}

function validateLimitArray(values: number[], label: string): number[] {
  const result = Array.from(values || [], Number)
  if (result.length !== 9 || result.some((value) => !Number.isFinite(value) || value < 0)) {
    throw new Error(`${label} displacement must contain nine non-negative values.`)
  }
  return result
}

function extent(points: Point2D[]): { max: number } {
  const xValues = points.map((point) => point[0])
  const yValues = points.map((point) => point[1])
  return {
    max: Math.max(
      Math.max(...xValues) - Math.min(...xValues),
      Math.max(...yValues) - Math.min(...yValues),
    ),
  }
}

function normalizePoint(point: Point2D, center: Point2D, scale: number): Point2D {
  return [(point[0] - center[0]) / scale, (point[1] - center[1]) / scale]
}

function squaredDistance(first: Point2D, second: Point2D): number {
  const xDifference = first[0] - second[0]
  const yDifference = first[1] - second[1]
  return xDifference * xDifference + yDifference * yDifference
}

function thinPlateKernelSquaredDistance(distanceSquared: number): number {
  return distanceSquared * Math.log(Math.max(distanceSquared, 1e-20))
}

function affineValue(point: Point2D, dimension: number, affineWeights: number[][]): number {
  return affineWeights[0][dimension] + point[0] * affineWeights[1][dimension] + point[1] * affineWeights[2][dimension]
}

function solveLinearSystem(matrix: number[][], rightHandSide: Point2D[]): Point2D[] {
  const matrixSize = matrix.length
  const augmented = matrix.map((row, rowIndex) => [...row, ...rightHandSide[rowIndex]])
  for (let column = 0; column < matrixSize; column += 1) {
    let pivotRow = column
    for (let row = column + 1; row < matrixSize; row += 1) {
      if (Math.abs(augmented[row][column]) > Math.abs(augmented[pivotRow][column])) pivotRow = row
    }
    if (Math.abs(augmented[pivotRow][column]) < 1e-12) throw new Error('TPS linear system is singular.')
    if (pivotRow !== column) [augmented[pivotRow], augmented[column]] = [augmented[column], augmented[pivotRow]]
    const pivot = augmented[column][column]
    for (let row = column + 1; row < matrixSize; row += 1) {
      const factor = augmented[row][column] / pivot
      if (Math.abs(factor) < 1e-15) continue
      for (let entry = column; entry < matrixSize + 2; entry += 1) augmented[row][entry] -= factor * augmented[column][entry]
    }
  }
  const solution = Array.from({ length: matrixSize }, () => [0, 0] as Point2D)
  for (let row = matrixSize - 1; row >= 0; row -= 1) {
    for (let dimension = 0; dimension < 2; dimension += 1) {
      let value = augmented[row][matrixSize + dimension]
      for (let column = row + 1; column < matrixSize; column += 1) value -= augmented[row][column] * solution[column][dimension]
      solution[row][dimension] = value / augmented[row][row]
    }
  }
  return solution
}

function countClips(rawValues: number[][], clippedValues: number[][]): number {
  let count = 0
  for (let frameIndex = 0; frameIndex < rawValues.length; frameIndex += 1) {
    for (let pointIndex = 0; pointIndex < rawValues[frameIndex].length; pointIndex += 1) {
      if (Math.abs(rawValues[frameIndex][pointIndex] - clippedValues[frameIndex][pointIndex]) > 1e-8) count += 1
    }
  }
  return count
}

function dot(first: Point2D, second: Point2D): number {
  return first[0] * second[0] + first[1] * second[1]
}

function subtract(first: Point2D, second: Point2D): Point2D {
  return [first[0] - second[0], first[1] - second[1]]
}

function clamp(value: number, minimum: number, maximum: number): number {
  return Math.min(Math.max(value, minimum), maximum)
}

function linspace(start: number, end: number, count: number): number[] {
  if (count === 1) return [start]
  return Array.from({ length: count }, (_, index) => start + ((end - start) * index) / (count - 1))
}
