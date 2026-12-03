package com.attendly.app.data.ocr

import android.content.Context
import android.net.Uri
import com.attendly.app.domain.logic.OcrTimetableTextParser
import com.attendly.app.domain.model.OcrParsedSlot
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class OcrScanResult(
    val rawText: String,
    val parsedSlots: List<OcrParsedSlot>
)

@Singleton
class MlKitTimetableScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun scanImageUri(uri: Uri): OcrScanResult = withContext(Dispatchers.Default) {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val rawText = suspendCancellableCoroutine<String> { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) cont.resumeWithException(error)
                }
            cont.invokeOnCancellation {
                runCatching { recognizer.close() }
            }
        }
        runCatching { recognizer.close() }
        OcrScanResult(
            rawText = rawText,
            parsedSlots = OcrTimetableTextParser.parse(rawText)
        )
    }
}
