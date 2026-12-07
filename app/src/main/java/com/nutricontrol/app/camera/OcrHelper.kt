package com.nutricontrol.app.camera

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

object OcrHelper {

    fun runOcr(
        context: Context,
        uri: Uri,
        onResult: (String) -> Unit
    ) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        try {
            val image = InputImage.fromFilePath(context, uri)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    onResult(result.text)
                }
                .addOnFailureListener {
                    recognizer.close()
                    onResult("")
                }
        } catch (_: Exception) {
            recognizer.close()
            onResult("")
        }
    }
}