package kevin.narvaez.com.approstrosister

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
import androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale

class CameraPreviewViewModel : ViewModel() {
    // Used to set up a link between the Camera and your UI.
    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest

    // Estado de la cámara actual
    private val _currentCameraSelector = MutableStateFlow(DEFAULT_FRONT_CAMERA)
    val currentCameraSelector: StateFlow<CameraSelector> = _currentCameraSelector.asStateFlow()

    // Estado de captura
    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    // URI de la imagen capturada
    private val _capturedImageUri= MutableStateFlow<Uri?>(null)
    val capturedImageUri: StateFlow<Uri?> = _capturedImageUri.asStateFlow()

    // URI de la imagen actual para ResultPage
    private val _currentImageUri = MutableStateFlow<Uri?>(null)
    val currentImageUri: StateFlow<Uri?> = _currentImageUri.asStateFlow()

    // *** CAMBIO: Usar MediaPipeResultBundle en lugar de lista custom ***
    private val _mediaPipeResultBundle = MutableStateFlow<MediaPipeResultBundle?>(null)
    val mediaPipeResultBundle: StateFlow<MediaPipeResultBundle?> = _mediaPipeResultBundle.asStateFlow()

    // Estado de procesamiento MediaPipe
    private val _isProcessingImage = MutableStateFlow(false)
    val isProcessingImage: StateFlow<Boolean> = _isProcessingImage.asStateFlow()

    // Error de MediaPipe
    private val _mediaPipeError = MutableStateFlow<String?>(null)
    val mediaPipeError: StateFlow<String?> = _mediaPipeError.asStateFlow()

    // *** CAMBIO: MediaPipeManager ***
    private var mediaPipeManager: MediaPipeManager? = null

    // Context para procesar imágenes
    private var appContext: Context? = null

    // Use cases de la camara (MANTIENEN IGUAL)
    private val cameraPreviewUseCase = Preview.Builder().build().apply {
        setSurfaceProvider { newSurfaceRequest ->
            _surfaceRequest.update { newSurfaceRequest }
        }
    }

    private val imageCapture = ImageCapture.Builder().build()

    // Referencias al ProcessCameraProvider (MANTIENEN IGUAL)
    private var processCameraProvider: ProcessCameraProvider? = null
    private var currentLifecycleOwner: LifecycleOwner? = null

    suspend fun bindToCamera(appContext: Context, lifecycleOwner: LifecycleOwner) {
        this.appContext = appContext
        currentLifecycleOwner = lifecycleOwner
        processCameraProvider = ProcessCameraProvider.awaitInstance(appContext)

        // *** CAMBIO: Inicializar MediaPipe ***
        initializeMediaPipe(appContext)

        bindCameraUseCases()

        try {
            awaitCancellation()
        }
        finally {
            processCameraProvider?.unbindAll()
        }
    }

    // *** NUEVO: Inicializar MediaPipe ***
    private fun initializeMediaPipe(context: Context) {
        if (mediaPipeManager == null) {
            mediaPipeManager = MediaPipeManager(context)
            if (mediaPipeManager?.initialize() == true) {
                Log.d("CameraViewModel", "✅ MediaPipe inicializado en ViewModel")
            } else {
                Log.e("CameraViewModel", "❌ Error inicializando MediaPipe en ViewModel")
            }
        }
    }

    // FUNCIONES DE CÁMARA (MANTIENEN IGUAL)
    private fun bindCameraUseCases() {
        val provider = processCameraProvider ?: return
        val lifecycleOwner = currentLifecycleOwner ?: return

        provider.unbindAll()
        provider.bindToLifecycle(
            lifecycleOwner,
            _currentCameraSelector.value,
            cameraPreviewUseCase,
            imageCapture
        )
    }

    fun switchCamera() {
        _currentCameraSelector.update { currentSelector ->
            if (currentSelector == DEFAULT_FRONT_CAMERA){
                DEFAULT_BACK_CAMERA
            } else {
                DEFAULT_FRONT_CAMERA
            }
        }
        bindCameraUseCases()
    }

    @SuppressLint("RestrictedApi")
    fun takePhoto(
        context: Context,
        onImageCaptured: (Uri) -> Unit,
        onError: (Exception) -> Unit
    ){
        _isCapturing.update { true }

        val imageFolder = File(context.getExternalFilesDir(null), "captured_images")
        if(!imageFolder.exists()){
            imageFolder.mkdirs()
        }

        val fileName = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
            .format(System.currentTimeMillis()) + ".jpg"

        val outputFile = File(imageFolder, fileName)
        val outputFileOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

        imageCapture.takePicture(
            outputFileOptions,
            androidx.camera.core.impl.utils.executor.CameraXExecutors.directExecutor(),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = Uri.fromFile(outputFile)
                    _capturedImageUri.update { savedUri }
                    _isCapturing.update { false }
                    setCurrentImageUri(savedUri)
                    onImageCaptured(savedUri)
                }

                override fun onError(exception: ImageCaptureException) {
                    _isCapturing.update { false }
                    onError(exception)
                }
            }
        )
    }

    fun onImageSelectedFromGallery(uri: Uri, onImageSelected: (Uri) -> Unit) {
        _capturedImageUri.update { uri }
        setCurrentImageUri(uri)
        onImageSelected(uri)
    }

    fun setCurrentImageUri(uri: Uri) {
        _currentImageUri.value = uri
        processImageWithMediaPipe(uri)
    }

    // *** CAMBIO PRINCIPAL: Usar patrón del FaceLandmarkerHelper ***
    private fun processImageWithMediaPipe(uri: Uri) {
        val context = appContext ?: return
        val manager = mediaPipeManager ?: return

        viewModelScope.launch {
            try {
                _isProcessingImage.value = true
                _mediaPipeError.value = null

                // Cargar bitmap desde URI
                val bitmap = loadBitmapFromUri(context, uri)
                if (bitmap == null) {
                    _mediaPipeError.value = "Error cargando imagen"
                    _isProcessingImage.value = false
                    return@launch
                }

                Log.d("CameraViewModel", "Procesando imagen: ${bitmap.width} x ${bitmap.height}")

                // *** USAR EL PATRÓN DEL FaceLandmarkerHelper.detectImage() ***
                val resultBundle = manager.detectImage(bitmap)

                if (resultBundle != null) {
                    Log.d("CameraViewModel", "✅ MediaPipe detectó ${resultBundle.result.faceLandmarks().size} rostros")
                    Log.d("CameraViewModel", "⏱️ Tiempo de inferencia: ${resultBundle.inferenceTime}ms")

                    _mediaPipeResultBundle.value = resultBundle
                    _isProcessingImage.value = false
                } else {
                    _mediaPipeError.value = "No se pudo procesar la imagen"
                    _isProcessingImage.value = false
                }

            } catch (e: Exception) {
                _mediaPipeError.value = "Error procesando imagen: ${e.message}"
                _isProcessingImage.value = false
                Log.e("CameraViewModel", "❌ Exception: ${e.message}")
            }
        }
    }

    // *** NUEVO: Función para cargar bitmap desde URI ***
    private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            Log.e("CameraViewModel", "Error cargando bitmap: ${e.message}")
            null
        }
    }

    // FUNCIONES DE UTILIDAD (MANTIENEN IGUAL)
    fun isFrontCamera(): Boolean {
        return _currentCameraSelector.value == DEFAULT_FRONT_CAMERA
    }

    fun clearCapturedImage() {
        _capturedImageUri.update { null }
    }

    fun clearCurrentImage() {
        _currentImageUri.value = null
        _mediaPipeResultBundle.value = null
        _isProcessingImage.value = false
        _mediaPipeError.value = null
    }

    // *** CAMBIO: Cerrar MediaPipe ***
    override fun onCleared() {
        super.onCleared()
        mediaPipeManager?.close()
        Log.d("CameraViewModel", "🧹 ViewModel limpiado, MediaPipe cerrado")
    }
}