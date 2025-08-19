package kevin.narvaez.com.approstrosister

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import kevin.narvaez.com.approstrosister.ui.theme.White
import kotlin.math.min

@Composable
fun FaceMeshOverlay(
    resultBundle: MediaPipeResultBundle?,
    canvasWidth: Float,
    canvasHeight: Float,
    modifier: Modifier = Modifier
) {
    if (resultBundle == null || canvasWidth <= 0 || canvasHeight <= 0) {
        return
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawMediaPipeFaces(
            faceLandmarkerResult = resultBundle.result,
            imageWidth = resultBundle.inputImageWidth,
            imageHeight = resultBundle.inputImageHeight,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )
    }
}

// *** LÓGICA EXACTA DEL OverlayView.draw() ***
private fun DrawScope.drawMediaPipeFaces(
    faceLandmarkerResult: FaceLandmarkerResult,
    imageWidth: Int,
    imageHeight: Int,
    canvasWidth: Float,
    canvasHeight: Float
) {
    if (faceLandmarkerResult.faceLandmarks().isNullOrEmpty()) {
        return
    }

    // *** COPIADO EXACTO DEL EJEMPLO ***
    val scaleFactor = min(canvasWidth / imageWidth, canvasHeight / imageHeight)
    val scaledImageWidth = imageWidth * scaleFactor
    val scaledImageHeight = imageHeight * scaleFactor
    val offsetX = (canvasWidth - scaledImageWidth) / 2f
    val offsetY = (canvasHeight - scaledImageHeight) / 2f

    // Iterate through each detected face
    faceLandmarkerResult.faceLandmarks().forEach { faceLandmarks ->
        // Draw all landmarks for the current face
        drawFaceLandmarks(faceLandmarks, offsetX, offsetY, imageWidth, imageHeight, scaleFactor)

        // Draw all connectors for the current face
        drawFaceConnectors(faceLandmarks, offsetX, offsetY, imageWidth, imageHeight, scaleFactor)
    }
}

// *** COPIADO EXACTO DEL OverlayView.drawFaceLandmarks() ***
private fun DrawScope.drawFaceLandmarks(
    faceLandmarks: List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>,
    offsetX: Float,
    offsetY: Float,
    imageWidth: Int,
    imageHeight: Int,
    scaleFactor: Float
) {
    faceLandmarks.forEach { landmark ->
        val x = landmark.x() * imageWidth * scaleFactor + offsetX
        val y = landmark.y() * imageHeight * scaleFactor + offsetY

        drawCircle(
            color = Color.Transparent,
            radius = 4f,
            center = Offset(x, y)
        )
    }
}

// *** COPIADO EXACTO DEL OverlayView.drawFaceConnectors() ***
private fun DrawScope.drawFaceConnectors(
    faceLandmarks: List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>,
    offsetX: Float,
    offsetY: Float,
    imageWidth: Int,
    imageHeight: Int,
    scaleFactor: Float
) {
    FaceLandmarker.FACE_LANDMARKS_CONNECTORS.filterNotNull().forEach { connector ->
        val startLandmark = faceLandmarks.getOrNull(connector.start())
        val endLandmark = faceLandmarks.getOrNull(connector.end())

        if (startLandmark != null && endLandmark != null) {
            val startX = startLandmark.x() * imageWidth * scaleFactor + offsetX
            val startY = startLandmark.y() * imageHeight * scaleFactor + offsetY
            val endX = endLandmark.x() * imageWidth * scaleFactor + offsetX
            val endY = endLandmark.y() * imageHeight * scaleFactor + offsetY

            drawLine(
                color = White,
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = 2f
            )
        }
    }
}