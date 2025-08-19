package kevin.narvaez.com.approstrosister

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kevin.narvaez.com.approstrosister.repository.MainRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// *** DATA CLASSES ***
data class AccesorioRecomendado(
    val id: String = "",
    val faceShapeId: String = "",
    val imagen: String = "",
    val tipo: String = ""
)

data class FaceShapeInfo(
    val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val maquillaje: String = "",
    val cabello: String = "",
    val accesoriosDescripcion: String = "",
    val imagen: String = ""
)

// *** VIEWMODEL SIMPLIFICADO ***
class AnalisisModel : ViewModel() {
    private val repository = MainRepository()

    // *** ESTADOS ***
    private val _faceShapeInfo = MutableStateFlow<FaceShapeInfo?>(null)
    val faceShapeInfo: StateFlow<FaceShapeInfo?> = _faceShapeInfo.asStateFlow()

    private val _accesorios = MutableStateFlow<List<AccesorioRecomendado>>(emptyList())
    val accesorios: StateFlow<List<AccesorioRecomendado>> = _accesorios.asStateFlow()

    private val _accesoriosLimitados = MutableStateFlow<List<AccesorioRecomendado>>(emptyList())
    val accesoriosLimitados: StateFlow<List<AccesorioRecomendado>> = _accesoriosLimitados.asStateFlow()

    private val _todasLasFormas = MutableStateFlow<List<FaceShapeInfo>>(emptyList())
    val todasLasFormas: StateFlow<List<FaceShapeInfo>> = _todasLasFormas.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingLimitados = MutableStateFlow(false)
    val isLoadingLimitados: StateFlow<Boolean> = _isLoadingLimitados.asStateFlow()

    private val _isUploadingImage = MutableStateFlow(false)
    val isUploadingImage: StateFlow<Boolean> = _isUploadingImage.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    //Estados para accesorios
    private val _accesoriosParaEdicion = MutableStateFlow<List<AccesorioRecomendado>>(emptyList())
    val accesoriosParaEdicion: StateFlow<List<AccesorioRecomendado>> = _accesoriosParaEdicion.asStateFlow()

    private val _isLoadingAccesorios = MutableStateFlow(false)
    val isLoadingAccesorios: StateFlow<Boolean> = _isLoadingAccesorios.asStateFlow()

    private val _isUploadingAccesorioImage = MutableStateFlow(false)
    val isUploadingAccesorioImage: StateFlow<Boolean> = _isUploadingAccesorioImage.asStateFlow()

    private val _selectedAccesorioTab = MutableStateFlow(0) // 0 = Edición, 1 = Creación
    val selectedAccesorioTab: StateFlow<Int> = _selectedAccesorioTab.asStateFlow()

    private val _nuevoAccesorioTipo = MutableStateFlow("")
    val nuevoAccesorioTipo: StateFlow<String> = _nuevoAccesorioTipo.asStateFlow()

    private val _accesorioError = MutableStateFlow<String?>(null)
    val accesorioError: StateFlow<String?> = _accesorioError.asStateFlow()

    // *** FUNCIONES PRINCIPALES ***
    fun loadAnalisisCompleto(detectedFaceShape: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val faceShapeId = mapFaceShapeToId(detectedFaceShape)
            if (faceShapeId == null) {
                _error.value = "Forma facial no reconocida: $detectedFaceShape"
                _isLoading.value = false
                return@launch
            }

            Log.d("AnalisisModel", "Cargando análisis para: $detectedFaceShape -> $faceShapeId")

            // Cargar info de forma facial
            repository.getFaceShapeInfo(faceShapeId)
                .onSuccess { info ->
                    _faceShapeInfo.value = info
                    Log.d("AnalisisModel", "Info facial: ${info.nombre}")
                }
                .onFailure {
                    _error.value = "Error cargando información facial"
                    Log.e("AnalisisModel", "Error info: ${it.message}")
                }

            // Cargar accesorios
            repository.getAccesoriosByFaceShape(faceShapeId)
                .onSuccess { lista ->
                    _accesorios.value = lista
                    Log.d("AnalisisModel", "${lista.size} accesorios cargados")
                }
                .onFailure {
                    Log.e("AnalisisModel", "Error accesorios: ${it.message}")
                    _accesorios.value = emptyList()
                }

            _isLoading.value = false
        }
    }

    fun cargarTodasLasFormasFaciales() {
        viewModelScope.launch {
            _isLoading.value = true

            repository.getAllFaceShapes()
                .onSuccess { listaCompleta ->
                    _todasLasFormas.value = listaCompleta
                    Log.d("AnalisisModel", "✅ ${listaCompleta.size} formas cargadas")
                }
                .onFailure { error ->
                    _error.value = error.message
                    Log.e("AnalisisModel", "❌ Error cargando formas: ${error.message}")
                }

            _isLoading.value = false
        }
    }

    fun loadAccesoriosLimitados(detectedFaceShape: String, limite: Int = 3) {
        viewModelScope.launch {
            _isLoadingLimitados.value = true

            val faceShapeId = mapFaceShapeToId(detectedFaceShape)
            if (faceShapeId == null) {
                Log.e("AnalisisModel", "Forma facial no reconocida: $detectedFaceShape")
                _accesoriosLimitados.value = emptyList()
                _isLoadingLimitados.value = false
                return@launch
            }

            repository.getAccesoriosByFaceShape(faceShapeId)
                .onSuccess { lista ->
                    _accesoriosLimitados.value = lista.take(limite)
                    Log.d("AnalisisModel", "✅ ${_accesoriosLimitados.value.size} accesorios limitados cargados")
                }
                .onFailure { exception ->
                    Log.e("AnalisisModel", "Error cargando accesorios limitados: ${exception.message}")
                    _accesoriosLimitados.value = emptyList()
                }

            _isLoadingLimitados.value = false
        }
    }

    fun restaurarImagenOriginal(id: String, imageUrl: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val updates = hashMapOf<String, Any>("imagen" to imageUrl)

            repository.updateFaceShape(id, updates)
                .onSuccess {
                    Log.d("AnalisisModel", "✅ Imagen restaurada a original: $imageUrl")
                    cargarTodasLasFormasFaciales() // Recargar datos
                }
                .onFailure { error ->
                    _error.value = "Error restaurando imagen: ${error.message}"
                    Log.e("AnalisisModel", "❌ Error restaurando imagen: ${error.message}")
                }

            _isLoading.value = false
        }
    }


    fun actualizarFormaFacial(
        id: String,
        descripcion: String,
        maquillaje: String,
        cabello: String,
        accesorios: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val updates = hashMapOf<String, Any>(
                "descripcion" to descripcion,
                "maquillaje" to maquillaje,
                "cabello" to cabello,
                "accesoriosDescripcion" to accesorios
            )

            repository.updateFaceShape(id, updates)
                .onSuccess {
                    Log.d("AnalisisModel", "✅ Forma facial actualizada: $id")
                    cargarTodasLasFormasFaciales() // Recargar datos
                }
                .onFailure { error ->
                    _error.value = "Error al guardar: ${error.message}"
                    Log.e("AnalisisModel", "❌ Error al actualizar: ${error.message}")
                }

            _isLoading.value = false
        }
    }

    fun actualizarImagenFormaFacial(
        id: String,
        imageUri: Uri,
        onSuccess: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isUploadingImage.value = true

            repository.updateFaceShapeWithImage(id, imageUri)
                .onSuccess { downloadUrl ->
                    Log.d("AnalisisModel", "✅ Imagen actualizada para: $id")
                    cargarTodasLasFormasFaciales() // Recargar datos
                    onSuccess(downloadUrl)
                }
                .onFailure { error ->
                    _error.value = "Error subiendo imagen: ${error.message}"
                    onError(error.message ?: "Error desconocido")
                }

            _isUploadingImage.value = false
        }
    }

    //Funciones para manipulacin facial
    fun setSelectedAccesorioTab(tab: Int) {
        _selectedAccesorioTab.value = tab
    }

    fun setNuevoAccesorioTipo(tipo: String) {
        _nuevoAccesorioTipo.value = tipo
    }

    fun cargarAccesoriosParaEdicion(faceShapeId: String) {
        viewModelScope.launch {
            _isLoadingAccesorios.value = true
            _accesorioError.value = null

            repository.getAccesoriosForEdit(faceShapeId)
                .onSuccess { lista ->
                    _accesoriosParaEdicion.value = lista
                    Log.d("AnalisisModel", "✅ ${lista.size} accesorios cargados para edición")
                }
                .onFailure { error ->
                    _accesorioError.value = "Error cargando accesorios: ${error.message}"
                    Log.e("AnalisisModel", "❌ Error cargando accesorios: ${error.message}")
                    _accesoriosParaEdicion.value = emptyList()
                }

            _isLoadingAccesorios.value = false
        }
    }

    fun actualizarAccesorio(
        id: String,
        nuevoTipo: String,
        imageUri: Uri? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isUploadingAccesorioImage.value = true
            _accesorioError.value = null

            val updates = hashMapOf<String, Any>("tipo" to nuevoTipo)

            if (imageUri != null) {
                // Actualizar con imagen
                repository.updateAccesorioWithImage(id, imageUri, updates)
                    .onSuccess {
                        Log.d("AnalisisModel", "✅ Accesorio actualizado con imagen: $id")
                        // Recargar la lista
                        val currentFaceShapeId = _faceShapeInfo.value?.id
                        if (currentFaceShapeId != null) {
                            cargarAccesoriosParaEdicion(currentFaceShapeId)
                        }
                        onSuccess()
                    }
                    .onFailure { error ->
                        _accesorioError.value = "Error actualizando accesorio: ${error.message}"
                        onError(error.message ?: "Error desconocido")
                    }
            } else {
                // Solo actualizar datos
                repository.updateAccesorio(id, updates)
                    .onSuccess {
                        Log.d("AnalisisModel", "✅ Accesorio actualizado: $id")
                        // Recargar la lista
                        val currentFaceShapeId = _faceShapeInfo.value?.id
                        if (currentFaceShapeId != null) {
                            cargarAccesoriosParaEdicion(currentFaceShapeId)
                        }
                        onSuccess()
                    }
                    .onFailure { error ->
                        _accesorioError.value = "Error actualizando accesorio: ${error.message}"
                        onError(error.message ?: "Error desconocido")
                    }
            }

            _isUploadingAccesorioImage.value = false
        }
    }

    fun eliminarAccesorio(
        id: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isLoadingAccesorios.value = true
            _accesorioError.value = null

            repository.deleteAccesorio(id)
                .onSuccess {
                    Log.d("AnalisisModel", "✅ Accesorio eliminado: $id")
                    // Recargar la lista
                    val currentFaceShapeId = _faceShapeInfo.value?.id
                    if (currentFaceShapeId != null) {
                        cargarAccesoriosParaEdicion(currentFaceShapeId)
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _accesorioError.value = "Error eliminando accesorio: ${error.message}"
                    onError(error.message ?: "Error desconocido")
                }

            _isLoadingAccesorios.value = false
        }
    }

    fun crearNuevoAccesorio(
        faceShapeId: String,
        tipo: String,
        imageUri: Uri,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isUploadingAccesorioImage.value = true
            _accesorioError.value = null

            val nuevoAccesorio = AccesorioRecomendado(
                faceShapeId = faceShapeId,
                tipo = tipo,
                imagen = "" // Se llenará en el repository
            )

            repository.createAccesorioWithImage(nuevoAccesorio, imageUri)
                .onSuccess { nuevoId ->
                    Log.d("AnalisisModel", "✅ Nuevo accesorio creado: $nuevoId")
                    // Limpiar campos de creación
                    _nuevoAccesorioTipo.value = ""
                    // Cambiar a tab de edición
                    _selectedAccesorioTab.value = 0
                    // Recargar la lista
                    cargarAccesoriosParaEdicion(faceShapeId)
                    onSuccess()
                }
                .onFailure { error ->
                    _accesorioError.value = "Error creando accesorio: ${error.message}"
                    onError(error.message ?: "Error desconocido")
                }

            _isUploadingAccesorioImage.value = false
        }
    }

    fun clearAccesorioError() {
        _accesorioError.value = null
    }

    // *** FUNCIONES AUXILIARES ***
    private fun mapFaceShapeToId(detectedShape: String): String? {
        return when (detectedShape) {
            "Alargada" -> "cara-alargada-001"
            "Redonda" -> "cara-redonda-006"
            "Ovalada" -> "cara-ovalada-005"
            "Cuadrada" -> "cara-cuadrado-003"
            "Corazón" -> "cara-corazon-002"
            "Diamante" -> "cara-diamante-004"
            else -> null
        }
    }


    fun clearData() {
        _faceShapeInfo.value = null
        _accesorios.value = emptyList()
        _accesoriosLimitados.value = emptyList()
        _todasLasFormas.value = emptyList()

        // Limpiar nuevos estados de accesorios
        _accesoriosParaEdicion.value = emptyList()
        _selectedAccesorioTab.value = 0
        _nuevoAccesorioTipo.value = ""
        _accesorioError.value = null

        _error.value = null
        _isLoading.value = false
        _isLoadingLimitados.value = false
        _isUploadingImage.value = false
        _isLoadingAccesorios.value = false
        _isUploadingAccesorioImage.value = false
    }

}