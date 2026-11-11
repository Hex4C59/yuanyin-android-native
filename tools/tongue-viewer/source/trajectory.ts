/** 统一轨迹数据模型与 CSV 解析校验，供所有 React 交互工具复用。 */

export type TrajectoryPoint = { x: number; y: number }
/** 表示同一帧中按固定点序排列的轨迹点。 */
export type TrajectoryFrame = TrajectoryPoint[]
/** frame-first：frames[frameIndex][pointIndex] = { x, y } */
export type Trajectory = TrajectoryFrame[]

export const TRAJECTORY_POINT_COUNT = 9

type CsvPointRow = TrajectoryPoint & { pointIndex: number }

/**
 * 解析 Point 轨迹 CSV，并按帧号和点号排序。
 *
 * @param text 包含 `frame_index`、`point_index`、`x`、`y` 列的 CSV 文本。
 * @returns 每帧包含九个点的 frame-first 轨迹。
 * @throws {Error} 缺少必需列或任一帧的点数不是九个时抛出。
 */
export function parseTrajectoryCsv(text: string): Trajectory {
  const lines = text.trim().split(/\r?\n/)
  const headers = lines[0].split(',')
  const frameColumn = headers.indexOf('frame_index')
  const pointColumn = headers.indexOf('point_index')
  const xColumn = headers.indexOf('x')
  const yColumn = headers.indexOf('y')
  if ([frameColumn, pointColumn, xColumn, yColumn].includes(-1)) {
    throw new Error('轨迹 CSV 缺少 frame_index、point_index、x 或 y 列')
  }
  const frameMap = new Map<number, CsvPointRow[]>()
  for (const line of lines.slice(1)) {
    if (!line.trim()) continue
    const row = line.split(',')
    const frameIndex = Number(row[frameColumn])
    if (!frameMap.has(frameIndex)) frameMap.set(frameIndex, [])
    frameMap.get(frameIndex)!.push({
      pointIndex: Number(row[pointColumn]),
      x: Number(row[xColumn]),
      y: Number(row[yColumn]),
    })
  }
  return [...frameMap.keys()]
    .sort((first, second) => first - second)
    .map((frameIndex) => {
      const points = [...frameMap.get(frameIndex)!].sort((first, second) => first.pointIndex - second.pointIndex)
      if (points.length !== TRAJECTORY_POINT_COUNT) {
        throw new Error(`轨迹帧 ${frameIndex} 不含 ${TRAJECTORY_POINT_COUNT} 个关键点`)
      }
      return points.map(({ x, y }) => ({ x, y }))
    })
}

/**
 * 查找一帧中 x 坐标最小的点，作为患者对齐锚点。
 *
 * @param frame 非空轨迹帧。
 * @returns 首个具有最小 x 坐标的原始点对象。
 * @throws {TypeError} 输入帧为空时抛出。
 */
export function leftmostPoint(frame: TrajectoryFrame): TrajectoryPoint {
  return frame.reduce((leftmost, point) => (point.x < leftmost.x ? point : leftmost))
}

/**
 * 按首帧最左点平移患者轨迹，消除整体原点差异而不改变运动形状。
 *
 * @param normal 提供目标锚点的非空正常轨迹。
 * @param patient 待平移的非空患者轨迹。
 * @returns 平移后的患者轨迹、平移量及两条原始轨迹的锚点。
 * @throws {TypeError} 任一轨迹没有可用首帧或首帧为空时抛出。
 */
export function alignPatientToNormal(
  normal: Trajectory,
  patient: Trajectory,
): { frames: Trajectory; offset: TrajectoryPoint; normalAnchor: TrajectoryPoint; patientAnchor: TrajectoryPoint } {
  const normalAnchor = leftmostPoint(normal[0])
  const patientAnchor = leftmostPoint(patient[0])
  const offset = { x: normalAnchor.x - patientAnchor.x, y: normalAnchor.y - patientAnchor.y }
  return {
    frames: patient.map((frame) => frame.map((point) => ({ x: point.x + offset.x, y: point.y + offset.y }))),
    offset,
    normalAnchor,
    patientAnchor,
  }
}

/**
 * 在归一化时间轴上线性重采样，再连续执行两次二项式平滑。
 *
 * @param source 输入轨迹；空轨迹返回空数组。
 * @param targetFrameCount 目标帧数，默认保持源帧数。
 * @returns 重采样并平滑后的新轨迹。
 */
export function resampleAndSmoothTrajectoryFrames(
  source: Trajectory,
  targetFrameCount = source.length,
): Trajectory {
  if (source.length === 0) return []
  const progress = (frameIndex: number) => (targetFrameCount <= 1 ? 0 : frameIndex / (targetFrameCount - 1))
  const atProgress = (value: number, axis: 'x' | 'y') => {
    const clamped = Math.min(Math.max(value, 0), 1)
    const position = clamped * (source.length - 1)
    const lower = Math.floor(position)
    const upper = Math.min(lower + 1, source.length - 1)
    const fraction = position - lower
    return source[lower].map((point, pointIndex) => {
      const low = point[axis]
      const high = source[upper][pointIndex][axis]
      return low + (high - low) * fraction
    })
  }
  const resampled = Array.from({ length: targetFrameCount }, (_, frameIndex) => {
    const p = progress(frameIndex)
    const x = atProgress(p, 'x')
    const y = atProgress(p, 'y')
    return x.map((value, pointIndex) => ({ x: value, y: y[pointIndex] }))
  })
  return smoothTrajectory(smoothTrajectory(resampled, 1, 0), 1, 0)
}

/**
 * 使用 `[1,4,6,4,1]/16` 核做时间平滑。
 *
 * @param trajectory 输入轨迹；不足五帧时原样返回。
 * @param kernelPower 平滑遍数。
 * @param startIndex 首个可参与窗口计算的起始帧偏移。
 * @returns 保留窗口之外帧值的平滑轨迹。
 */
export function smoothTrajectory(trajectory: Trajectory, kernelPower = 1, startIndex = 0): Trajectory {
  if (trajectory.length < 5) return trajectory
  const kernel = [1, 4, 6, 4, 1]
  const divisor = 16
  const result = trajectory.map((frame) => frame.map((point) => ({ x: point.x, y: point.y })))
  for (let pass = 0; pass < kernelPower; pass += 1) {
    for (let frameIndex = startIndex + 2; frameIndex < trajectory.length - 2; frameIndex += 1) {
      const neighbours = trajectory
        .slice(frameIndex - 2, frameIndex + 3)
        .map((frame) => frame.map((point) => [point.x, point.y] as const))
      result[frameIndex] = Array.from({ length: TRAJECTORY_POINT_COUNT }, (_, pointIndex) => {
        const x = neighbours.reduce((sum, frame, kernelIndex) => sum + frame[pointIndex][0] * kernel[kernelIndex], 0) / divisor
        const y = neighbours.reduce((sum, frame, kernelIndex) => sum + frame[pointIndex][1] * kernel[kernelIndex], 0) / divisor
        return { x, y }
      })
    }
  }
  return result
}

/**
 * 计算点序列的中位帧，作为相对运动基线。
 *
 * @param trajectory 输入轨迹；空轨迹返回空帧。
 * @returns 各点坐标分别取中位数形成的基线帧。
 */
export function medianFrame(trajectory: Trajectory): TrajectoryFrame {
  if (trajectory.length === 0) return []
  return Array.from({ length: TRAJECTORY_POINT_COUNT }, (_, pointIndex) => {
    const values = trajectory.map((frame) => frame[pointIndex])
    const sortedX = values.map((point) => point.x).sort((a, b) => a - b)
    const sortedY = values.map((point) => point.y).sort((a, b) => a - b)
    const middle = Math.floor(sortedX.length / 2)
    return { x: sortedX[middle], y: sortedY[middle] }
  })
}

/**
 * 每帧减去中位基线，保留相对运动。
 *
 * @param trajectory 输入轨迹。
 * @returns 与输入帧数和点数一致的相对运动轨迹。
 */
export function relativeMotion(trajectory: Trajectory): Trajectory {
  const baseline = medianFrame(trajectory)
  return trajectory.map((frame) =>
    frame.map((point, pointIndex) => ({
      x: point.x - baseline[pointIndex].x,
      y: point.y - baseline[pointIndex].y,
    })),
  )
}

/**
 * 计算点序列的单位切向量及其顺时针旋转 90° 得到的法向量。
 *
 * @param points 按舌面顺序排列的轨迹点。
 * @returns 与输入点逐项对应的切向量和法向量。
 */
export function tangentAndNormal(points: TrajectoryFrame): { tangent: TrajectoryPoint[]; normal: TrajectoryPoint[] } {
  const tangent = points.map((_, index) => {
    const previous = points[Math.max(index - 1, 0)]
    const next = points[Math.min(index + 1, points.length - 1)]
    const dx = next.x - previous.x
    const dy = next.y - previous.y
    const length = Math.hypot(dx, dy) || 1
    return { x: dx / length, y: dy / length }
  })
  const normal = tangent.map((t) => ({ x: -t.y, y: t.x }))
  return { tangent, normal }
}

/**
 * 把源轨迹的相对运动投影到目标模板，可按弧长缩放并限制位移。
 *
 * @param source 提供相对运动的源轨迹。
 * @param template 接收运动的目标舌形模板。
 * @param options 切向/法向增益、弧长缩放方式和逐点位移限制。
 * @returns 迁移后的轨迹，以及源步长和位移裁剪次数。
 */
export function migrateMotionToTemplate(
  source: Trajectory,
  template: TrajectoryFrame,
  options: {
    tangentialGain?: number
    normalGain?: number
    arcLengthScale?: 'by-template' | 'by-source'
    maximumTangentialDisplacement?: number[]
    maximumInwardNormalDisplacement?: number[]
  } = {},
): { frames: Trajectory; quality: { maximumSourceStep: number; tangentialClipCount: number; normalClipCount: number } } {
  const tangentialGain = options.tangentialGain ?? 0.5
  const normalGain = options.normalGain ?? 0.5
  const sourceTangent = tangentAndNormal(medianFrame(source))
  const templateTangent = tangentAndNormal(template)
  const sourceArcLength = arcLengthPoints(medianFrame(source))
  const templateArcLength = arcLengthPoints(template)
  const arcLengthRatio = (options.arcLengthScale ?? 'by-template') === 'by-template'
    ? templateArcLength / Math.max(sourceArcLength, 1)
    : 1
  const relative = relativeMotion(source)
  let tangentialClipCount = 0
  let normalClipCount = 0
  const frames = relative.map((frame) =>
    frame.map((point, pointIndex) => {
      const tangentialComponent = point.x * sourceTangent.tangent[pointIndex].x + point.y * sourceTangent.tangent[pointIndex].y
      const normalComponent = point.x * sourceTangent.normal[pointIndex].x + point.y * sourceTangent.normal[pointIndex].y
      const scaledTangential = tangentialComponent * arcLengthRatio * tangentialGain
      const scaledNormal = normalComponent * arcLengthRatio * normalGain
      const maximumTangential = options.maximumTangentialDisplacement?.[pointIndex]
      const maximumInward = options.maximumInwardNormalDisplacement?.[pointIndex]
      const clippedTangential = maximumTangential !== undefined ? Math.min(scaledTangential, maximumTangential) : scaledTangential
      const clippedNormal = maximumInward !== undefined ? Math.max(scaledNormal, maximumInward) : scaledNormal
      if (clippedTangential !== scaledTangential) tangentialClipCount += 1
      if (clippedNormal !== scaledNormal) normalClipCount += 1
      const t = templateTangent.tangent[pointIndex]
      const n = templateTangent.normal[pointIndex]
      return {
        x: template[pointIndex].x + clippedTangential * t.x + clippedNormal * n.x,
        y: template[pointIndex].y + clippedTangential * t.y + clippedNormal * n.y,
      }
    }),
  )
  const maximumSourceStep = Math.max(
    ...source.flatMap((frame) => frame.slice(1).map((point, index) => Math.hypot(point.x - frame[index].x, point.y - frame[index].y))),
    0,
  )
  return { frames, quality: { maximumSourceStep, tangentialClipCount, normalClipCount } }
}

/**
 * 平移迁移序列的各帧，使第 0 帧与共享模板重合。
 *
 * @param frames 待平移的迁移轨迹；空轨迹会原样返回。
 * @param template 第 0 帧应对齐的共享模板。
 * @returns 保留逐帧相对位移、以模板为首帧的轨迹。
 */
export function rebaseTransferredFramesToTemplate(frames: Trajectory, template: TrajectoryFrame): Trajectory {
  if (!frames.length) return frames
  const baseOffset = frames[0].map((point, pointIndex) => ({
    x: template[pointIndex].x - point.x,
    y: template[pointIndex].y - point.y,
  }))
  return frames.map((frame) =>
    frame.map((point, pointIndex) => ({
      x: point.x + baseOffset[pointIndex].x,
      y: point.y + baseOffset[pointIndex].y,
    })),
  )
}

/**
 * 计算轨迹点首尾相连形成的折线长度。
 *
 * @param points 按折线顺序排列的点；少于两个点时长度为 0。
 * @returns 相邻点欧氏距离之和。
 */
export function arcLengthPoints(points: TrajectoryFrame): number {
  return points.slice(1).reduce((length, _, index) => length + Math.hypot(points[index + 1].x - points[index].x, points[index + 1].y - points[index].y), 0)
}

/**
 * 校验九点模板坐标均为有限数且 x 严格递增。
 *
 * @param points 待校验的模板坐标。
 * @param label 错误消息中使用的模板名称。
 * @throws {Error} 点数、坐标有限性或 x 顺序不符合要求时抛出。
 */
export function validateTemplatePoints(points: TrajectoryFrame, label = '模板'): void {
  if (!Array.isArray(points) || points.length !== TRAJECTORY_POINT_COUNT) {
    throw new Error(`${label}必须包含 ${TRAJECTORY_POINT_COUNT} 个点`)
  }
  points.forEach((point, index) => {
    if (!Number.isFinite(point.x) || !Number.isFinite(point.y)) {
      throw new Error(`${label}点 ${index} 坐标不是有限数`)
    }
    if (index > 0 && point.x <= points[index - 1].x) {
      throw new Error(`${label}点 x 必须严格递增`)
    }
  })
}
