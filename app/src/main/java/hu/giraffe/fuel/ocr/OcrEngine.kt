package hu.giraffe.fuel.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Offline OCR Google ML Kit beépített modellel.
 * A fénykép soha nem hagyja el a készüléket.
 * Gyenge eredmény esetén kontrasztnövelt, szürkeárnyalatos változattal újrapróbálkozik
 * (LED/LCD és hétszegmenses kijelzőknél segít).
 */
object OcrEngine {

    suspend fun recognizeFile(context: Context, file: File): String {
        val image = InputImage.fromFilePath(context, Uri.fromFile(file))
        val first = runRecognizer(image)
        if (first.count { it.isDigit() } >= 4) return first
        // Második próbálkozás előfeldolgozott képpel
        val enhanced = withContext(Dispatchers.IO) { enhance(file) } ?: return first
        val second = runRecognizer(InputImage.fromBitmap(enhanced, 0))
        return if (second.count { it.isDigit() } > first.count { it.isDigit() }) second else first
    }

    private suspend fun runRecognizer(image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener { e ->
                    recognizer.close()
                    if (cont.isActive) cont.resumeWithException(e)
                }
        }

    private fun enhance(file: File): Bitmap? {
        val original = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val scaled = if (original.width > 1600) {
            val ratio = 1600f / original.width
            Bitmap.createScaledBitmap(original, 1600, (original.height * ratio).toInt(), true)
        } else original
        val out = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        // Szürkeárnyalat + kontraszt
        val matrix = ColorMatrix().apply {
            setSaturation(0f)
            val contrast = 1.6f
            val translate = (-0.5f * contrast + 0.5f) * 255f
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        return out
    }
}
