package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.model.HeroAvatar
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object CustomFaceStore {
    private const val DIR_NAME = "custom_faces"

    fun heroDir(context: Context, hero: HeroAvatar): File =
        File(File(context.filesDir, DIR_NAME), hero.id)

    fun headFile(context: Context, hero: HeroAvatar): File =
        File(heroDir(context, hero), "head.png")

    fun hairFile(context: Context, hero: HeroAvatar): File =
        File(heroDir(context, hero), "hair.png")

    fun cardFile(context: Context, hero: HeroAvatar): File =
        File(heroDir(context, hero), "card.png")

    fun hasCustomFace(context: Context, hero: HeroAvatar): Boolean =
        headFile(context, hero).let { it.exists() && it.length() > 0L } &&
            cardFile(context, hero).let { it.exists() && it.length() > 0L }

    fun clearCustomFace(context: Context, hero: HeroAvatar) {
        val dir = heroDir(context, hero)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }
}

sealed class FaceCropResult {
    data object Success : FaceCropResult()
    data object NoFaceDetected : FaceCropResult()
    data object LoadError : FaceCropResult()
}

object PhotoFaceProcessor {

    suspend fun processAndSaveFace(
        context: Context,
        uri: Uri,
        hero: HeroAvatar
    ): FaceCropResult = withContext(Dispatchers.Default) {
        val sourceBitmap = decodeOrientedBitmap(context, uri, maxDim = 1440)
            ?: return@withContext FaceCropResult.LoadError

        try {
            val faces = detectFaces(sourceBitmap)
            val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                ?: return@withContext FaceCropResult.NoFaceDetected

            val metrics = extractFaceMetrics(primaryFace, sourceBitmap.width, sourceBitmap.height)
            val headAtlas = buildHeadUvAtlas(sourceBitmap, metrics)
            val hairSwatch = buildHairSwatch(sourceBitmap, metrics)
            val cardPortrait = buildCardPortrait(sourceBitmap, metrics)

            withContext(Dispatchers.IO) {
                val dir = CustomFaceStore.heroDir(context, hero)
                if (!dir.exists()) dir.mkdirs()

                savePng(headAtlas, CustomFaceStore.headFile(context, hero))
                savePng(hairSwatch, CustomFaceStore.hairFile(context, hero))
                savePng(cardPortrait, CustomFaceStore.cardFile(context, hero))
            }

            headAtlas.recycle()
            hairSwatch.recycle()
            cardPortrait.recycle()
            FaceCropResult.Success
        } finally {
            sourceBitmap.recycle()
        }
    }

    private data class FaceMetrics(
        val eyeMidX: Float,
        val eyeMidY: Float,
        val eyeDist: Float,
        val rollDeg: Float,
        val box: Rect
    )

    private fun extractFaceMetrics(face: Face, imgW: Int, imgH: Int): FaceMetrics {
        val lEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val box = face.boundingBox

        if (lEye != null && rEye != null) {
            val leftScreen = if (lEye.x <= rEye.x) lEye else rEye
            val rightScreen = if (lEye.x <= rEye.x) rEye else lEye
            val dx = rightScreen.x - leftScreen.x
            val dy = rightScreen.y - leftScreen.y
            val dist = hypot(dx, dy).coerceAtLeast(box.width() * 0.25f)
            val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            return FaceMetrics(
                eyeMidX = (leftScreen.x + rightScreen.x) * 0.5f,
                eyeMidY = (leftScreen.y + rightScreen.y) * 0.5f,
                eyeDist = dist,
                rollDeg = angleDeg,
                box = box
            )
        }

        val fallbackDist = (box.width() * 0.44f).coerceAtLeast(imgW * 0.06f)
        return FaceMetrics(
            eyeMidX = box.centerX().toFloat().coerceIn(0f, imgW.toFloat()),
            eyeMidY = (box.top + box.height() * 0.38f).coerceIn(0f, imgH.toFloat()),
            eyeDist = fallbackDist,
            rollDeg = -face.headEulerAngleZ,
            box = box
        )
    }

    /**
     * Generates a 1024x512 seamless 360-degree UV atlas matching SculptedHeadMesh:
     * eyes leveled at (u=0.44/0.56, v=0.39) -> y=200, eyeDist=123px,
     * nose tip at (512, 266), chin around y=358.
     */
    private fun buildHeadUvAtlas(src: Bitmap, metrics: FaceMetrics): Bitmap {
        val atlasW = 1024
        val atlasH = 512
        val targetEyeMidX = 512f
        val targetEyeMidY = 200f
        val targetEyeDist = 123f

        val scale = targetEyeDist / metrics.eyeDist.coerceAtLeast(16f)
        val faceMatrix = Matrix().apply {
            postTranslate(-metrics.eyeMidX, -metrics.eyeMidY)
            postRotate(-metrics.rollDeg)
            postScale(scale, scale)
            postTranslate(targetEyeMidX, targetEyeMidY)
        }

        val alignedFace = Bitmap.createBitmap(atlasW, atlasH, Bitmap.Config.ARGB_8888)
        val alignedCanvas = Canvas(alignedFace)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        alignedCanvas.drawBitmap(src, faceMatrix, paint)

        val skinColor = sampleAverageColor(
            alignedFace,
            listOf(
                Rect(442, 264, 474, 294),
                Rect(550, 264, 582, 294),
                Rect(496, 152, 528, 174)
            ),
            fallback = Color.rgb(224, 184, 160)
        )

        val hairPatch = buildHairSwatch(src, metrics)
        val atlas = Bitmap.createBitmap(atlasW, atlasH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(atlas)

        // Base skin fill for lower face & neck
        canvas.drawColor(skinColor)

        // Tile mirrored hair texture cleanly across the upper & back 72% of the head UV
        val hairBandBottom = 368
        val tileSize = 256
        var tx = 0
        while (tx < atlasW) {
            var ty = 0
            while (ty < hairBandBottom) {
                val dst = Rect(tx, ty, tx + tileSize, min(ty + tileSize, hairBandBottom))
                val srcRect = Rect(0, 0, tileSize, dst.height())
                canvas.drawBitmap(hairPatch, srcRect, dst, paint)
                ty += tileSize
            }
            tx += tileSize
        }
        hairPatch.recycle()

        // Soft vertical fade from hair band into chin/neck skin tone (y = 310..368)
        val fadePaint = Paint().apply {
            shader = LinearGradient(
                0f, 305f, 0f, 368f,
                Color.TRANSPARENT, skinColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 305f, atlasW.toFloat(), 368f, fadePaint)

        // Composite the aligned face with smooth elliptical alpha feathering
        val atlasPixels = IntArray(atlasW * atlasH)
        val facePixels = IntArray(atlasW * atlasH)
        atlas.getPixels(atlasPixels, 0, atlasW, 0, 0, atlasW, atlasH)
        alignedFace.getPixels(facePixels, 0, atlasW, 0, 0, atlasW, atlasH)
        alignedFace.recycle()

        val cx = 512f
        val cy = 248f
        val rx = 168f
        val ry = 158f

        val yStart = max(0, (cy - ry).toInt())
        val yEnd = min(atlasH - 1, (cy + ry).toInt())
        val xStart = max(0, (cx - rx).toInt())
        val xEnd = min(atlasW - 1, (cx + rx).toInt())

        for (y in yStart..yEnd) {
            val dy = (y - cy) / ry
            val rowOffset = y * atlasW
            for (x in xStart..xEnd) {
                val dx = (x - cx) / rx
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                if (dist < 1f) {
                    val alpha = if (dist <= 0.62f) {
                        1f
                    } else {
                        val t = ((1f - dist) / 0.38f).coerceIn(0f, 1f)
                        t * t * (3f - 2f * t)
                    }
                    val idx = rowOffset + x
                    val bg = atlasPixels[idx]
                    val fg = facePixels[idx]
                    // Only blend where alignedFace actually had pixels
                    val fgA = Color.alpha(fg) / 255f
                    val mix = alpha * fgA
                    val r = (Color.red(bg) * (1f - mix) + Color.red(fg) * mix).toInt().coerceIn(0, 255)
                    val g = (Color.green(bg) * (1f - mix) + Color.green(fg) * mix).toInt().coerceIn(0, 255)
                    val b = (Color.blue(bg) * (1f - mix) + Color.blue(fg) * mix).toInt().coerceIn(0, 255)
                    atlasPixels[idx] = Color.rgb(r, g, b)
                }
            }
        }

        atlas.setPixels(atlasPixels, 0, atlasW, 0, 0, atlasW, atlasH)
        return atlas
    }

    /**
     * Extracts a 256x256 seamless mirrored hair texture patch from just above the forehead.
     */
    private fun buildHairSwatch(src: Bitmap, metrics: FaceMetrics): Bitmap {
        val size = 256
        val half = 128
        val swatchQuarter = Bitmap.createBitmap(half, half, Bitmap.Config.ARGB_8888)
        val c = Canvas(swatchQuarter)

        val hairSampleW = (metrics.eyeDist * 1.15f).coerceAtLeast(36f)
        val hairCenterX = metrics.eyeMidX
        val hairCenterY = (metrics.eyeMidY - metrics.eyeDist * 1.05f).coerceIn(8f, src.height - 8f)

        val m = Matrix().apply {
            postTranslate(-hairCenterX, -hairCenterY)
            postRotate(-metrics.rollDeg)
            val s = half.toFloat() / hairSampleW
            postScale(s, s)
            postTranslate(half * 0.5f, half * 0.5f)
        }
        c.drawColor(Color.rgb(68, 52, 40))
        c.drawBitmap(src, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        // Tile 2x2 with horizontal + vertical mirroring so edges have zero seams
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(out)
        val p = Paint(Paint.FILTER_BITMAP_FLAG)

        outCanvas.drawBitmap(swatchQuarter, 0f, 0f, p)
        outCanvas.drawBitmap(swatchQuarter, Matrix().apply { postScale(-1f, 1f); postTranslate(size.toFloat(), 0f) }, p)
        outCanvas.drawBitmap(swatchQuarter, Matrix().apply { postScale(1f, -1f); postTranslate(0f, size.toFloat()) }, p)
        outCanvas.drawBitmap(swatchQuarter, Matrix().apply { postScale(-1f, -1f); postTranslate(size.toFloat(), size.toFloat()) }, p)
        swatchQuarter.recycle()
        return out
    }

    /**
     * Produces a crisp 512x640 upright portrait card crop centered on the detected face.
     */
    private fun buildCardPortrait(src: Bitmap, metrics: FaceMetrics): Bitmap {
        val w = 512
        val h = 640
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(235, 242, 250))

        val targetEyeDist = 112f
        val scale = (targetEyeDist / metrics.eyeDist.coerceAtLeast(16f)).coerceIn(0.2f, 6f)
        val m = Matrix().apply {
            postTranslate(-metrics.eyeMidX, -metrics.eyeMidY)
            postRotate(-metrics.rollDeg * 0.7f)
            postScale(scale, scale)
            postTranslate(w * 0.5f, h * 0.41f)
        }
        canvas.drawBitmap(src, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun sampleAverageColor(bmp: Bitmap, regions: List<Rect>, fallback: Int): Int {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        for (rect in regions) {
            val left = rect.left.coerceIn(0, bmp.width - 1)
            val right = rect.right.coerceIn(left + 1, bmp.width)
            val top = rect.top.coerceIn(0, bmp.height - 1)
            val bottom = rect.bottom.coerceIn(top + 1, bmp.height)
            for (y in top until bottom step 2) {
                for (x in left until right step 2) {
                    val px = bmp.getPixel(x, y)
                    if (Color.alpha(px) > 200) {
                        rSum += Color.red(px)
                        gSum += Color.green(px)
                        bSum += Color.blue(px)
                        count++
                    }
                }
            }
        }
        if (count == 0L) return fallback
        return Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while ((rawW / sampleSize) > maxDim * 2 || (rawH / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide > maxDim) {
            val downscale = maxDim.toFloat() / maxSide.toFloat()
            matrix.postScale(downscale, downscale)
        }

        if (matrix.isIdentity) return decoded
        val transformed = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (transformed != decoded) decoded.recycle()
        return transformed
    }

    private suspend fun detectFaces(bitmap: Bitmap): List<Face> {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.12f)
            .build()
        val detector = FaceDetection.getClient(options)
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        return suspendCancellableCoroutine { cont ->
            detector.process(inputImage)
                .addOnSuccessListener { faces ->
                    detector.close()
                    if (cont.isActive) cont.resume(faces)
                }
                .addOnFailureListener {
                    detector.close()
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
    }

    private fun savePng(bitmap: Bitmap, file: File) {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
    }
}
