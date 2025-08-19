package kevin.narvaez.com.approstrosister

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs
import kotlin.math.sqrt

// *** SIMPLE: Solo configuraciones de visualización ***
data class VisualizationSettings(
    val showMesh: Boolean = true,
    val showContour: Boolean = false,  // Por defecto OFF
    val showBoundingBox: Boolean = false, // Por defecto OFF
    val meshColor: Color = Color.Yellow,
    val pointSize: Float = 4f
)

class FaceMeshResultViewModel : ViewModel() {

    // *** SIMPLE: Solo los estados esenciales ***
    private val _faceCount = MutableStateFlow(0)
    val faceCount: StateFlow<Int> = _faceCount.asStateFlow()

    private val _detectionInfo = MutableStateFlow("")
    val detectionInfo: StateFlow<String> = _detectionInfo.asStateFlow()

    private val _isProcessingResults = MutableStateFlow(false)
    val isProcessingResults: StateFlow<Boolean> = _isProcessingResults.asStateFlow()

    private val _visualizationSettings = MutableStateFlow(VisualizationSettings())
    val visualizationSettings: StateFlow<VisualizationSettings> = _visualizationSettings.asStateFlow()

    //Estados para analizis facial
    private val _faceShape = MutableStateFlow<String?>(null)
    val faceShape: StateFlow<String?> = _faceShape.asStateFlow()

    private val _faceAnalysisData = MutableStateFlow<FaceAnalysisData?>(null)
    val faceAnalysisData: StateFlow<FaceAnalysisData?> = _faceAnalysisData.asStateFlow()

    //Dataclass para clasificacion
    data class FaceAnalysisData(
        val faceShape: String,
        val heightWidthRadio: Float,
        val foreheadJawRadio: Float,
        val confidence: Float
    )

    //CONSTANTES del Landmark (478 puntos)
    companion object{
        private const val FACE_TOP=10            // Punto superior frente
        private const val  FACE_BOTTOM= 152      // Punto inferior mentón
        private const val LEFT_CHEEK = 234       // Mejilla izquierda
        private const val RIGHT_CHEEK = 454      // Mejilla derecha
        private const val LEFT_JAW = 172         // Esquina mandíbula izquierda
        private const val RIGHT_JAW = 397        // Esquina mandíbula derecha
        private const val LEFT_FOREHEAD = 21     // Lado izquierdo frente
        private const val RIGHT_FOREHEAD = 251   // Lado derecho frente
    }

    //Funcion para determinar tipo cara
    private fun analyzeFaceShape(landmarks: List<NormalizedLandmark>): FaceAnalysisData?{
        if(landmarks.size < 478){
            Log.w("FaceMeshResultVM", "⚠️ Landmarks insuficientes: ${landmarks.size}")
            return  null
        }

        try {
            //Calcular Dimensiones basicas
            val faceHeight = landmarks[FACE_BOTTOM].y() - landmarks[FACE_TOP].y()
            val faceWidth = landmarks[RIGHT_CHEEK].x() - landmarks[LEFT_CHEEK].x()

            //Calcular ancho frente y mandibula
            val foreheadWidth = landmarks[RIGHT_FOREHEAD].x() - landmarks[LEFT_FOREHEAD].x()
            val jawWidth = landmarks[RIGHT_JAW].x() - landmarks[LEFT_JAW].x()

            //Calcular ratios
            val heightWidthRatio = faceHeight / faceWidth
            val foreheadJawRatio = foreheadWidth / jawWidth

            //Clasificar forma de cara
            val faceShape = classifyFaceShape(heightWidthRatio, foreheadJawRatio, faceWidth, faceHeight)

            //Calcular confianza
            val confidence = calculateConfidence(heightWidthRatio, foreheadJawRatio)

            return FaceAnalysisData(faceShape, heightWidthRatio, foreheadJawRatio, confidence)
        }
        catch (e: Exception){
            Log.e("FaceMeshResultVM", "Error en analisi facial: ${e.message}")
            return  null
        }
    }

    //FUNCIONES DE CLASIFICACION
    //FUNCION DE CLASIFICACION PRINCIPAL
    private fun classifyFaceShape(
        heightWidthRatio: Float,
        foreheadJawRatio: Float,
        faceWidth: Float,
        faceHeight: Float
    ): String {
        return when {
            // CARA REDONDA: altura ≈ ancho
            heightWidthRatio <= 1.3f && heightWidthRatio >= 1.0f -> "Redonda"

            // CARA OVALADA: altura > ancho, proporciones equilibradas
            heightWidthRatio in 1.3f..1.6f && foreheadJawRatio in 0.9f..1.1f -> "Ovalada"

            // CARA ALARGADA: altura >> ancho
            heightWidthRatio > 1.6f -> "Alargada"

            // CARA CUADRADA: similar ancho frente y mandíbula
            heightWidthRatio <= 1.3f && foreheadJawRatio in 0.9f..1.1f -> "Cuadrada"

            // CARA CORAZÓN: frente más ancha que mandíbula
            foreheadJawRatio > 1.15f -> "Corazón"

            // CARA DIAMANTE: mandíbula más ancha que frente
            foreheadJawRatio < 0.85f -> "Diamante"

            // DEFAULT
            else -> "Ovalada"
        }
    }

    //Funcion de Confianza
    private fun calculateConfidence(heightWidthRatio: Float, foreheadJawRatio: Float): Float {
        // Confianza simple basada en qué tan "típicos" son los ratios
        val heightConfidence = when {
            heightWidthRatio in 1.2f..1.5f -> 0.9f  // Rango ideal
            heightWidthRatio in 1.0f..1.8f -> 0.7f  // Rango bueno
            else -> 0.5f  // Rango dudoso
        }

        val ratioConfidence = when {
            foreheadJawRatio in 0.8f..1.2f -> 0.9f
            foreheadJawRatio in 0.7f..1.3f -> 0.7f
            else -> 0.5f
        }

        return (heightConfidence + ratioConfidence) / 2f
    }



    // *** CAMBIO: Recibir MediaPipeResultBundle directamente ***
    fun processMediaPipeResults(resultBundle: MediaPipeResultBundle) {
        Log.d("FaceMeshResultVM", "🔄 Procesando ResultBundle de MediaPipe")

        viewModelScope.launch {
            _isProcessingResults.value = true

            val facesDetected = resultBundle.result.faceLandmarks().size
            val landmarksPerFace = if (facesDetected > 0) {
                resultBundle.result.faceLandmarks()[0].size
            } else {
                0
            }

            _faceCount.value = facesDetected
            _detectionInfo.value = when (facesDetected) {
                0 -> "No se detectaron rostros"
                1 -> "1 rostro detectado con $landmarksPerFace landmarks"
                else -> "$facesDetected rostros detectados"
            }

            if (facesDetected > 0) {
                val firstFaceLandmarks = resultBundle.result.faceLandmarks()[0]
                val analysisData = analyzeFaceShape(firstFaceLandmarks)

                analysisData?.let { data ->
                    _faceShape.value = data.faceShape
                    _faceAnalysisData.value = data
                    Log.d("FaceMeshResultVM", "🎯 Forma facial detectada: ${data.faceShape}")
                }
            } else {
                _faceShape.value = null
                _faceAnalysisData.value = null
            }


            Log.d("FaceMeshResultVM", "✅ ${_detectionInfo.value}")
            Log.d("FaceMeshResultVM", "⏱️ Tiempo de inferencia: ${resultBundle.inferenceTime}ms")
            Log.d("FaceMeshResultVM", "📐 Imagen: ${resultBundle.inputImageWidth}x${resultBundle.inputImageHeight}")

            _isProcessingResults.value = false
        }
    }

    // *** SIMPLE: Solo toggle de mesh (lo más importante) ***
    fun toggleMeshVisibility() {
        _visualizationSettings.value = _visualizationSettings.value.copy(
            showMesh = !_visualizationSettings.value.showMesh
        )
        Log.d("FaceMeshResultVM", "🎛️ Mesh visibility: ${_visualizationSettings.value.showMesh}")
    }

    fun toggleContourVisibility() {
        _visualizationSettings.value = _visualizationSettings.value.copy(
            showContour = !_visualizationSettings.value.showContour
        )
        Log.d("FaceMeshResultVM", "🎛️ Contour visibility: ${_visualizationSettings.value.showContour}")
    }

    fun toggleBoundingBoxVisibility() {
        _visualizationSettings.value = _visualizationSettings.value.copy(
            showBoundingBox = !_visualizationSettings.value.showBoundingBox
        )
        Log.d("FaceMeshResultVM", "🎛️ BoundingBox visibility: ${_visualizationSettings.value.showBoundingBox}")
    }

    fun updateMeshColor(color: Color) {
        _visualizationSettings.value = _visualizationSettings.value.copy(
            meshColor = color
        )
        Log.d("FaceMeshResultVM", "🎨 Mesh color updated")
    }

    // *** SIMPLE: Limpiar ***
    fun clearResults() {
        _faceCount.value = 0
        _detectionInfo.value = ""
        _isProcessingResults.value = false
        Log.d("FaceMeshResultVM", "🧹 Resultados limpiados")
    }
}