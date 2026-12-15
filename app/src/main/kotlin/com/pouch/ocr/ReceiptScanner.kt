package com.pouch.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pouch.domain.ReceiptParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Reads text from a receipt photo with Google ML Kit (on the phone, offline, free).
 * Third-party integration for Stage 3.
 */
class ReceiptScanner(private val context: Context) {

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun scan(imageUri: Uri): ReceiptParser.Result {
        // Decoding a photo is slow and blocking: done off the main thread so the
        // "Reading receipt…" screen keeps animating.
        val (bitmap, rotation) = withContext(Dispatchers.IO) { loadScaled(imageUri) }

        val image = InputImage.fromBitmap(bitmap, rotation)
        val text = suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
        val lines = text.textBlocks
            .flatMap { it.lines }
            .map { line ->
                ReceiptParser.Line(
                    text = line.text,
                    top = line.boundingBox?.top ?: 0,
                    bottom = line.boundingBox?.bottom ?: 0,
                )
            }
            .sortedBy { it.top }
        return ReceiptParser.parse(lines)
    }

    /**
     * Decodes the photo scaled down so its long side is about [MAX_SIDE_PX]–2×[MAX_SIDE_PX] px.
     * A 50 MP photo would need ~200 MB as a bitmap; OCR only needs a fraction of that.
     * Returns the bitmap and its EXIF rotation (0, 90, 180 or 270), which ML Kit applies itself.
     */
    private fun loadScaled(uri: Uri): Pair<Bitmap, Int> {
        val resolver = context.contentResolver

        // 1. Read only the image size, without decoding the pixels.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IOException("Could not open the photo")
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (longSide <= 0) throw IOException("This file is not a photo")

        // 2. Decode at a smaller size: every doubling of inSampleSize halves width and height.
        var sampleSize = 1
        while (longSide / (sampleSize * 2) >= MAX_SIDE_PX) sampleSize *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Could not read the photo")

        // 3. Phone cameras store "rotate this photo" in EXIF instead of rotating the pixels.
        val rotation = resolver.openInputStream(uri)?.use(::exifRotation) ?: 0

        return bitmap to rotation
    }

    private fun exifRotation(stream: InputStream): Int = try {
        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (e: IOException) {
        0   // no EXIF data (e.g. a PNG screenshot): use the photo as it is
    }

    private companion object {
        /** Long side of the photo given to OCR, in pixels. Raise it if small print stops being read. */
        const val MAX_SIDE_PX = 2000
    }
}
