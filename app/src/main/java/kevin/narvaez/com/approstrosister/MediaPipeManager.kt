package kevin.narvaez.com.approstrosister

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult

class MediaPipeManager(private val context: Context) {

    private var faceLandmarker: FaceLandmarker? = null

    companion object {
        private const val MP_FACE_LANDMARKER_TASK = "face_landmarker.task"
        private const val TAG = "MediaPipeManager"
    }

    // *** COPIADO EXACTO DEL FaceLandmarkerHelper ***
    fun initialize(): Boolean {
        return try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MP_FACE_LANDMARKER_TASK)
                .build()

            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setMinFaceDetectionConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setMinFacePresenceConfidence(0.5f)
                .setNumFaces(5)
                .setRunningMode(RunningMode.IMAGE)
                .build()

            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
            Log.d(TAG, "✅ MediaPipe inicializado correctamente")
            true
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error inicializando MediaPipe: ${e.message}")
            e.printStackTrace()
            false
        }
    }

    fun detectImage(bitmap: Bitmap): MediaPipeResultBundle? {
        if (faceLandmarker == null) {
            Log.e(TAG, "FaceLandmarker no inicializado")
            return null
        }

        return try {
            val startTime = SystemClock.uptimeMillis()

            // Convert the input Bitmap object to an MPImage object to run inference
            val mpImage = BitmapImageBuilder(bitmap).build()

            // Run face landmarker using MediaPipe Face Landmarker API
            faceLandmarker?.detect(mpImage)?.let { landmarkResult ->
                val inferenceTimeMs = SystemClock.uptimeMillis() - startTime

                Log.d(TAG, "✅ Detectados ${landmarkResult.faceLandmarks().size} rostros en ${inferenceTimeMs}ms")

                MediaPipeResultBundle(
                    result = landmarkResult,
                    inferenceTime = inferenceTimeMs,
                    inputImageHeight = bitmap.height,
                    inputImageWidth = bitmap.width
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error detectando: ${e.message}")
            null
        }
    }

    fun close() {
        faceLandmarker?.close()
        faceLandmarker = null
        Log.d(TAG, "🧹 MediaPipe cerrado")
    }
}

// *** COPIADO EXACTO DEL FaceLandmarkerHelper.ResultBundle ***
data class MediaPipeResultBundle(
    val result: FaceLandmarkerResult,
    val inferenceTime: Long,
    val inputImageHeight: Int,
    val inputImageWidth: Int
)