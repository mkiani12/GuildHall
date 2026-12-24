package com.example.games.deadofwinter.ui.components

import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.example.core.theme.DeadOfWinterArtPalette
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.model.DowExposureFace
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal data class Vec3(val x: Float, val y: Float, val z: Float)

private operator fun Vec3.plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
private operator fun Vec3.minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
private operator fun Vec3.times(scale: Float) = Vec3(x * scale, y * scale, z * scale)

private fun Vec3.dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

private fun Vec3.cross(other: Vec3): Vec3 = Vec3(
    y * other.z - z * other.y,
    z * other.x - x * other.z,
    x * other.y - y * other.x,
)

private fun Vec3.length(): Float = sqrt(x * x + y * y + z * z)

private fun Vec3.normalized(): Vec3 {
    val len = length().coerceAtLeast(1e-6f)
    return Vec3(x / len, y / len, z / len)
}

internal data class Quat(val x: Float, val y: Float, val z: Float, val w: Float)

private fun Quat.normalized(): Quat {
    val len = sqrt(x * x + y * y + z * z + w * w).coerceAtLeast(1e-6f)
    return Quat(x / len, y / len, z / len, w / len)
}

private fun quatMul(a: Quat, b: Quat): Quat = Quat(
    w = a.w * b.w - a.x * b.x - a.y * b.y - a.z * b.z,
    x = a.w * b.x + a.x * b.w + a.y * b.z - a.z * b.y,
    y = a.w * b.y - a.x * b.z + a.y * b.w + a.z * b.x,
    z = a.w * b.z + a.x * b.y - a.y * b.x + a.z * b.w,
)

private fun quatFromAxisAngle(axis: Vec3, degrees: Float): Quat {
    val half = (degrees * PI / 360.0).toFloat()
    val s = sin(half)
    val unitAxis = axis.normalized()
    return Quat(unitAxis.x * s, unitAxis.y * s, unitAxis.z * s, cos(half))
}

private fun quatFromEulerDegrees(xDeg: Float, yDeg: Float, zDeg: Float): Quat {
    val qx = quatFromAxisAngle(Vec3(1f, 0f, 0f), xDeg)
    val qy = quatFromAxisAngle(Vec3(0f, 1f, 0f), yDeg)
    val qz = quatFromAxisAngle(Vec3(0f, 0f, 1f), zDeg)
    return quatMul(qz, quatMul(qy, qx))
}

private fun quatFromTo(from: Vec3, to: Vec3): Quat {
    val a = from.normalized()
    val b = to.normalized()
    val d = a.dot(b).coerceIn(-1f, 1f)
    if (d > 0.9999f) return Quat(0f, 0f, 0f, 1f)
    if (d < -0.9999f) {
        val axis = if (abs(a.x) < 0.9f) a.cross(Vec3(1f, 0f, 0f)) else a.cross(Vec3(0f, 1f, 0f))
        return quatFromAxisAngle(axis, 180f)
    }
    val cross = a.cross(b)
    return Quat(cross.x, cross.y, cross.z, 1f + d).normalized()
}

private fun rotate(q: Quat, v: Vec3): Vec3 {
    val qv = Vec3(q.x, q.y, q.z)
    val t = qv.cross(v) * 2f
    return v + t * q.w + qv.cross(t)
}

internal data class DowDieFace3D(
    val index: Int,
    val normal: Vec3,
    val center: Vec3,
    val vertices: List<Vec3>,
    val basisU: Vec3,
    val basisV: Vec3,
    val radius: Float,
    val symbol: DowExposureFace,
)

internal data class DowDieRestPose(
    val quaternion: Quat,
    val outcomeFaceIndex: Int,
)

/** The generated artwork stamped onto each d12 face. */
internal data class DowDieFaceArt(
    val blank: ImageBitmap?,
    val wound: ImageBitmap?,
    val frostbite: ImageBitmap?,
    val bitten: ImageBitmap?,
)

internal data class DowDieGhostPose(
    val xDp: Float,
    val liftDp: Float,
    val rotXDeg: Float,
    val rotYDeg: Float,
    val rotZDeg: Float,
    val weight: Float,
)

private val dieFaceArtPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

/**
 * Real 3D regular dodecahedron (12 pentagonal faces, 20 vertices) for the exposure d12.
 * Faces are built from the dual icosahedron normals so every face is an exact planar pentagon.
 */
internal object DowDodecahedron3D {
    private val phi = ((1.0 + sqrt(5.0)) / 2.0).toFloat()
    private val invPhi = 1f / phi

    private val symbols: List<DowExposureFace> = List(12) { index ->
        when {
            index < 6 -> DowExposureFace.BLANK
            index < 9 -> DowExposureFace.WOUND
            index < 11 -> DowExposureFace.FROSTBITE
            else -> DowExposureFace.BITTEN
        }
    }

    private val rawVertices: List<Vec3> = buildList {
        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                for (sz in listOf(-1f, 1f)) add(Vec3(sx, sy, sz))
            }
        }
        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                add(Vec3(0f, sx * invPhi, sy * phi))
                add(Vec3(sx * invPhi, sy * phi, 0f))
                add(Vec3(sx * phi, 0f, sy * invPhi))
            }
        }
    }.map { it.normalized() }

    private val faceNormals: List<Vec3> = buildList {
        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                add(Vec3(0f, sx * phi, sy))
            }
        }
        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                add(Vec3(sx * phi, sy, 0f))
            }
        }
        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                add(Vec3(sx, 0f, sy * phi))
            }
        }
    }.map { it.normalized() }

    val faces: List<DowDieFace3D> = faceNormals.mapIndexed { index, normal ->
        val dots = rawVertices.map { it.dot(normal) }
        val maxDot = dots.max()
        val faceVertices = rawVertices.filterIndexed { i, _ -> dots[i] >= maxDot - 0.001f }
        val center = (faceVertices.reduce { acc, v -> acc + v } * (1f / faceVertices.size.toFloat()))
        val radius = faceVertices.map { (it - center).length() }.average().toFloat()
        val basisU = (faceVertices.first() - center).normalized()
        val basisV = normal.cross(basisU).normalized()
        val ordered = faceVertices.sortedBy { vertex ->
            val d = vertex - center
            atan2(d.dot(basisV), d.dot(basisU))
        }
        DowDieFace3D(
            index = index,
            normal = normal,
            center = center,
            vertices = ordered,
            basisU = basisU,
            basisV = basisV,
            radius = radius,
            symbol = symbols[index],
        )
    }

    fun restPose(outcome: DowExposureFace, eventId: Long): DowDieRestPose {
        val candidates = faces.filter { it.symbol == outcome }.map { it.index }
            .ifEmpty { faces.map { it.index } }
        val seed = abs(eventId).toInt()
        val outcomeFaceIndex = candidates[seed % candidates.size]
        val face = faces[outcomeFaceIndex]
        // Land flat: the rolled face looks straight at the camera with no residual tilt or spin.
        val align = quatFromTo(face.normal, Vec3(0f, 0f, 1f))
        // Keep the pentagon upright (one vertex at the top of the screen).
        val firstVertex = rotate(align, face.vertices.first() - face.center)
        val angleDeg = (atan2(firstVertex.y, firstVertex.x) * 180.0 / PI).toFloat()
        val upright = quatFromAxisAngle(Vec3(0f, 0f, 1f), -90f - angleDeg)
        return DowDieRestPose(
            quaternion = quatMul(upright, align).normalized(),
            outcomeFaceIndex = outcomeFaceIndex,
        )
    }
}

private const val DIE_CAMERA_DISTANCE = 4.5f
private const val DIE_RADIUS_FRACTION = 0.39f

/** Shared with the overlay so motion ghosts line up with the rendered die's size. */
internal const val DOW_DIE_RADIUS_FRACTION = DIE_RADIUS_FRACTION

private data class ProjectedFace(
    val face: DowDieFace3D,
    val path: Path,
    val center: Offset,
    val screenRadius: Float,
    val depth: Float,
    val brightness: Float,
)

private fun projectPoint(
    world: Vec3,
    rotation: Quat,
    cx: Float,
    cy: Float,
    radiusPx: Float,
): Offset {
    val r = rotate(rotation, world)
    val persp = DIE_CAMERA_DISTANCE / (DIE_CAMERA_DISTANCE - r.z).coerceAtLeast(0.12f)
    return Offset(cx + r.x * radiusPx * persp, cy + r.y * radiusPx * persp)
}

private fun faceLocalPoint(face: DowDieFace3D, u: Float, v: Float): Vec3 =
    face.center + face.basisU * (u * face.radius) + face.basisV * (v * face.radius)

private fun projectFaceLocal(
    face: DowDieFace3D,
    u: Float,
    v: Float,
    rotation: Quat,
    cx: Float,
    cy: Float,
    radiusPx: Float,
): Offset = projectPoint(faceLocalPoint(face, u, v), rotation, cx, cy, radiusPx)

private fun buildPath(points: List<Offset>): Path = Path().apply {
    points.forEachIndexed { index, point ->
        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
    close()
}

/**
 * Draws the tumbling/landed dodecahedron with real perspective projection, back-face culling,
 * per-face diffuse/specular lighting, beveled pentagons, engraved face symbols and a reveal glint.
 */
internal fun DrawScope.drawExposureD12ThreeD(
    accent: Color,
    glyphPop: Float,
    glow: Float,
    landed: Boolean,
    spinRotXDeg: Float,
    spinRotYDeg: Float,
    spinRotZDeg: Float,
    restPose: DowDieRestPose,
    glintProgress: Float,
    faceArt: DowDieFaceArt,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val radiusPx = size.minDimension * DIE_RADIUS_FRACTION
    val spin = quatFromEulerDegrees(spinRotXDeg, spinRotYDeg, spinRotZDeg)
    val rotation = quatMul(spin, restPose.quaternion).normalized()
    val lightDir = Vec3(-0.46f, -0.60f, 0.66f).normalized()
    val halfVec = (lightDir + Vec3(0f, 0f, 1f)).normalized()

    if (landed && glow > 0.001f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.42f * glow),
                    accent.copy(alpha = 0.15f * glow),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = radiusPx * 1.45f,
            ),
            radius = radiusPx * 1.45f,
            center = Offset(cx, cy),
        )
    }

    val visible = ArrayList<ProjectedFace>(6)
    DowDodecahedron3D.faces.forEach { face ->
        val rotatedNormal = rotate(rotation, face.normal)
        val rotatedCenter = rotate(rotation, face.center)
        val toCamera = Vec3(0f, 0f, DIE_CAMERA_DISTANCE) - rotatedCenter
        if (rotatedNormal.dot(toCamera) <= 0.015f) return@forEach
        val projected = face.vertices.map { vertex -> projectPoint(vertex, rotation, cx, cy, radiusPx) }
        val centerProj = projectPoint(face.center, rotation, cx, cy, radiusPx)
        val screenRadius = (projected.first() - centerProj).getDistance().coerceAtLeast(1f)
        val diffuse = rotatedNormal.dot(lightDir).coerceAtLeast(0f)
        visible += ProjectedFace(
            face = face,
            path = buildPath(projected),
            center = centerProj,
            screenRadius = screenRadius,
            depth = rotatedCenter.z,
            brightness = (0.24f + 0.76f * diffuse).coerceIn(0f, 1f),
        )
    }
    visible.sortBy { it.depth }

    val darkBody = DeadOfWinterArtPalette.C_FF350910
    val deepRed = DeadOfWinterArtPalette.C_FF4A0A12
    val midRed = DeadOfWinterArtPalette.C_FFA81E2B
    val brightRed = DeadOfWinterArtPalette.C_FFDD4350
    val rimLight = DeadOfWinterArtPalette.C_FFFF7A84
    val outline = DeadOfWinterArtPalette.C_FF24050A

    visible.forEach { projectedFace ->
        val face = projectedFace.face
        val brightness = projectedFace.brightness
        val depthFactor = ((projectedFace.depth + 1f) * 0.5f).coerceIn(0f, 1f)
        val baseColor = lerp(deepRed, brightRed, brightness)
        val faceColor = lerp(
            darkBody,
            lerp(midRed, baseColor, 0.84f + 0.16f * depthFactor),
            0.88f + 0.12f * brightness,
        )
        // Soft per-face light falloff (bright toward the key light, deep crimson in the corners).
        val gradientCenter = Offset(
            projectedFace.center.x - projectedFace.screenRadius * 0.34f,
            projectedFace.center.y - projectedFace.screenRadius * 0.42f,
        )
        drawPath(
            path = projectedFace.path,
            brush = Brush.radialGradient(
                colors = listOf(
                    lerp(faceColor, Color.White, 0.14f + 0.08f * brightness),
                    faceColor,
                    lerp(faceColor, Color.Black, 0.36f),
                ),
                center = gradientCenter,
                radius = projectedFace.screenRadius * 1.55f,
            ),
        )

        // Specular sheen on faces aimed at the key light.
        val lightNormal = rotate(rotation, face.normal)
        val specular = lightNormal.dot(halfVec).coerceAtLeast(0f).pow(20f) * 0.34f
        if (specular > 0.01f) {
            drawPath(path = projectedFace.path, color = Color.White.copy(alpha = specular))
        }

        // Beveled inner pentagon.
        val innerPoints = face.vertices.map { vertex ->
            val point = projectPoint(vertex, rotation, cx, cy, radiusPx)
            val dx = projectedFace.center.x - point.x
            val dy = projectedFace.center.y - point.y
            Offset(point.x + dx * 0.16f, point.y + dy * 0.16f)
        }
        val innerPath = buildPath(innerPoints)
        drawPath(
            path = innerPath,
            color = lerp(faceColor, rimLight, 0.16f + 0.17f * brightness),
        )

        // Crisp dark outer edge, subtle brass rim and lit inner bevel line.
        drawPath(
            path = projectedFace.path,
            color = outline.copy(alpha = 0.96f),
            style = Stroke(
                width = (projectedFace.screenRadius * 0.075f).coerceAtLeast(1.1f),
                join = StrokeJoin.Round,
            ),
        )
        drawPath(
            path = projectedFace.path,
            color = DeadOfWinterPalette.ExposureDieGold.copy(alpha = 0.22f + 0.42f * brightness),
            style = Stroke(
                width = (projectedFace.screenRadius * 0.026f).coerceAtLeast(0.7f),
                join = StrokeJoin.Round,
            ),
        )
        drawPath(
            path = innerPath,
            color = rimLight.copy(alpha = 0.20f + 0.34f * brightness),
            style = Stroke(
                width = (projectedFace.screenRadius * 0.030f).coerceAtLeast(0.7f),
                join = StrokeJoin.Round,
            ),
        )

        // Subtle per-edge catchlight where the face turns toward the key light.
        val edgeLight = listOf(
            DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.16f + 0.24f * brightness),
            DeadOfWinterPalette.ExposureDieGold.copy(alpha = 0.12f + 0.22f * brightness),
        )
        val edgePoints = face.vertices.map { projectPoint(it, rotation, cx, cy, radiusPx) }
        for (i in edgePoints.indices) {
            val a = edgePoints[i]
            val b = edgePoints[(i + 1) % edgePoints.size]
            val midWorld = (face.vertices[i] + face.vertices[(i + 1) % face.vertices.size]) * 0.5f
            val edgeDirection = rotate(rotation, face.center - midWorld)
            val catching = edgeDirection.dot(lightDir).coerceAtLeast(0f)
            if (catching > 0.04f) {
                drawLine(
                    color = edgeLight[i % edgeLight.size].copy(
                        alpha = (0.18f + 0.40f * catching) * (0.35f + 0.65f * brightness),
                    ),
                    start = a,
                    end = b,
                    strokeWidth = (projectedFace.screenRadius * 0.028f).coerceAtLeast(0.8f),
                    cap = StrokeCap.Round,
                )
            }
        }

        val isOutcomeFace = face.index == restPose.outcomeFaceIndex
        val pop = if (landed && isOutcomeFace) glyphPop.coerceIn(0.90f, 1.25f) else 1f
        val art = when (face.symbol) {
            DowExposureFace.BLANK -> faceArt.blank
            DowExposureFace.WOUND -> faceArt.wound
            DowExposureFace.FROSTBITE -> faceArt.frostbite
            DowExposureFace.BITTEN -> faceArt.bitten
        }
        if (art != null) {
            drawFaceArt3D(
                image = art,
                face = face,
                rotation = rotation,
                cx = cx,
                cy = cy,
                radiusPx = radiusPx,
                alpha = if (isOutcomeFace && landed) 1f else 0.96f,
                pop = pop,
                brightness = brightness,
                specular = specular,
            )
        }
    }

    if (landed && glintProgress > 0.001f && glintProgress < 0.999f) {
        val outcomeFace = DowDodecahedron3D.faces[restPose.outcomeFaceIndex]
        val glintPath = buildPath(
            outcomeFace.vertices.map { projectPoint(it, rotation, cx, cy, radiusPx) },
        )
        val glintAlpha = sin(glintProgress * PI.toFloat()).coerceIn(0f, 1f) * 0.38f
        val gx = cx - radiusPx * 1.25f + glintProgress * radiusPx * 2.5f
        clipPath(glintPath) {
            drawLine(
                color = Color.White.copy(alpha = glintAlpha),
                start = Offset(gx + radiusPx * 0.34f, cy - radiusPx * 1.4f),
                end = Offset(gx - radiusPx * 0.34f, cy + radiusPx * 1.4f),
                strokeWidth = radiusPx * 0.18f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = glintAlpha * 0.72f),
                start = Offset(gx + radiusPx * 0.55f, cy - radiusPx * 1.4f),
                end = Offset(gx - radiusPx * 0.13f, cy + radiusPx * 1.4f),
                strokeWidth = radiusPx * 0.06f,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawFaceArt3D(
    image: ImageBitmap,
    face: DowDieFace3D,
    rotation: Quat,
    cx: Float,
    cy: Float,
    radiusPx: Float,
    alpha: Float,
    pop: Float,
    brightness: Float,
    specular: Float,
) {
    val center = projectPoint(face.center, rotation, cx, cy, radiusPx)
    val uVec = projectPoint(face.center + face.basisU * face.radius, rotation, cx, cy, radiusPx) - center
    val vVec = projectPoint(face.center + face.basisV * face.radius, rotation, cx, cy, radiusPx) - center
    val scaledPop = pop.coerceIn(0.4f, 1.35f)
    fun projectedCircle(radiusFactor: Float) = buildPath(
        (0 until 28).map { index ->
            val angle = index * (2.0 * PI / 28.0)
            projectFaceLocal(
                face = face,
                u = cos(angle).toFloat() * radiusFactor * scaledPop,
                v = sin(angle).toFloat() * radiusFactor * scaledPop,
                rotation = rotation,
                cx = cx,
                cy = cy,
                radiusPx = radiusPx,
            )
        },
    )
    // Dark recessed bezel ring so the painted medallion sits inside the crimson pentagon.
    drawPath(
        path = projectedCircle(0.805f),
        color = DeadOfWinterArtPalette.C_FF24050A.copy(alpha = 0.80f * alpha),
    )
    drawPath(
        path = projectedCircle(0.805f),
        color = DeadOfWinterPalette.ExposureDieGold.copy(alpha = 0.38f + 0.32f * alpha),
        style = Stroke(width = (radiusPx * 0.016f).coerceAtLeast(0.8f)),
    )
    val clip = projectedCircle(0.775f)
    val bitmap = image.asAndroidBitmap()
    val halfSpan = 0.785f * scaledPop
    val width = bitmap.width.toFloat().coerceAtLeast(1f)
    val height = bitmap.height.toFloat().coerceAtLeast(1f)
    val matrix = Matrix()
    matrix.setValues(
        floatArrayOf(
            uVec.x * (2f * halfSpan) / width,
            vVec.x * (2f * halfSpan) / height,
            center.x - (uVec.x + vVec.x) * halfSpan,
            uVec.y * (2f * halfSpan) / width,
            vVec.y * (2f * halfSpan) / height,
            center.y - (uVec.y + vVec.y) * halfSpan,
            0f,
            0f,
            1f,
        ),
    )
    dieFaceArtPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
    clipPath(clip) {
        val native = drawContext.canvas.nativeCanvas
        val save = native.save()
        native.concat(matrix)
        native.drawBitmap(bitmap, 0f, 0f, dieFaceArtPaint)
        native.restoreToCount(save)
        // Tie the painted medallion into the face's lighting: shade turned-away faces and add
        // the key-light sheen on top of the artwork.
        if (brightness < 0.95f) {
            drawPath(
                path = clip,
                color = DeadOfWinterArtPalette.C_FF24050A.copy(
                    alpha = ((0.95f - brightness) * 0.58f * alpha).coerceIn(0f, 0.52f),
                ),
            )
        }
        if (specular > 0.01f) {
            drawPath(
                path = clip,
                color = Color.White.copy(alpha = specular * 0.30f * alpha),
            )
        }
    }
}

/**
 * Draws soft 3D ghost silhouettes of the dodecahedron along its physics trajectory so the throw
 * reads as a fast tumbling solid rather than a single sprite sliding across the table.
 */
internal fun DrawScope.drawExposureD12Ghosts(
    ghosts: List<DowDieGhostPose>,
    baseX: Float,
    baseY: Float,
    radiusPx: Float,
    restPose: DowDieRestPose,
    alpha: Float,
) {
    ghosts.forEach { ghost ->
        val rotation = quatMul(
            quatFromEulerDegrees(ghost.rotXDeg, ghost.rotYDeg, ghost.rotZDeg),
            restPose.quaternion,
        ).normalized()
        val cx = baseX + ghost.xDp.dp.toPx()
        val cy = baseY - ghost.liftDp.dp.toPx()
        val weight = ghost.weight.coerceIn(0f, 1f) * alpha
        if (weight <= 0.01f) return@forEach
        DowDodecahedron3D.faces.forEach { face ->
            val normal = rotate(rotation, face.normal)
            val center = rotate(rotation, face.center)
            val toCamera = Vec3(0f, 0f, DIE_CAMERA_DISTANCE) - center
            if (normal.dot(toCamera) <= 0.015f) return@forEach
            val points = face.vertices.map { projectPoint(it, rotation, cx, cy, radiusPx) }
            val path = buildPath(points)
            drawPath(
                path = path,
                color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.055f * weight),
            )
            drawPath(
                path = path,
                color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.26f * weight),
                style = Stroke(width = (radiusPx * 0.016f).coerceAtLeast(0.8f), join = StrokeJoin.Round),
            )
        }
    }
}
