package kevin.narvaez.com.approstrosister.pages

import android.net.Uri
import android.util.Log
import android.widget.Space
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kevin.narvaez.com.approstrosister.AccesorioRecomendado
import kevin.narvaez.com.approstrosister.AnalisisModel
import kevin.narvaez.com.approstrosister.ui.theme.Background
import kevin.narvaez.com.approstrosister.ui.theme.Black
import kevin.narvaez.com.approstrosister.ui.theme.Blue
import kevin.narvaez.com.approstrosister.ui.theme.Grey
import kevin.narvaez.com.approstrosister.ui.theme.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdministracionPage(
    modifier: Modifier = Modifier,
    analisisModel: AnalisisModel,
    navController: NavController
) {
    // *** ESTADOS ***
    val todasLasFormas by analisisModel.todasLasFormas.collectAsState()
    val isLoading by analisisModel.isLoading.collectAsState()
    val isUploadingImage by analisisModel.isUploadingImage.collectAsState()
    val error by analisisModel.error.collectAsState()

    var selectedId by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    var editableDescripcion by remember { mutableStateOf("") }
    var editableMaquillaje by remember { mutableStateOf("") }
    var editableCabello by remember { mutableStateOf("") }
    var editableAccesorios by remember { mutableStateOf("") }

    val accesoriosParaEdicion by analisisModel.accesoriosParaEdicion.collectAsState()
    val isLoadingAccesorios by analisisModel.isLoadingAccesorios.collectAsState()
    val isUploadingAccesorioImage by analisisModel.isUploadingAccesorioImage.collectAsState()
    val selectedAccesorioTab by analisisModel.selectedAccesorioTab.collectAsState()
    val nuevoAccesorioTipo by analisisModel.nuevoAccesorioTipo.collectAsState()
    val accesorioError by analisisModel.accesorioError.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var accesorioToDelete by remember { mutableStateOf<AccesorioRecomendado?>(null) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var editingAccesorioId by remember { mutableStateOf("") }


    var originalDescripcion by remember { mutableStateOf("") }
    var originalMaquillaje by remember { mutableStateOf("") }
    var originalCabello by remember { mutableStateOf("") }
    var originalAccesorios by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    var originalImagen by remember { mutableStateOf("") }


    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            if (editingAccesorioId.isNotEmpty()) {
                // Es para accesorio
                val accesorio = accesoriosParaEdicion.find { it.id == editingAccesorioId }
                accesorio?.let {
                    analisisModel.actualizarAccesorio(
                        id = editingAccesorioId,
                        nuevoTipo = it.tipo,
                        imageUri = selectedUri,
                        onSuccess = {
                            Log.d("ADMIN", "✅ Imagen de accesorio actualizada")
                            editingAccesorioId = "" // Limpiar
                        },
                        onError = { error ->
                            Log.e("ADMIN", "❌ Error actualizando imagen: $error")
                            editingAccesorioId = "" // Limpiar
                        }
                    )
                }
            } else if (selectedId.isNotEmpty()) {
                // Es para forma facial (código existente)
                analisisModel.actualizarImagenFormaFacial(
                    id = selectedId,
                    imageUri = selectedUri,
                    onSuccess = { url ->
                        Log.d("ADMIN", "✅ Imagen subida: $url")
                    },
                    onError = { error ->
                        Log.e("ADMIN", "Error subiendo imagen: $error")
                    }
                )
            }
        }
    }


    val newAccesorioImageLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            uri?.let { selectedUri ->
                if (selectedId.isNotEmpty() && nuevoAccesorioTipo.isNotEmpty()) {
                    analisisModel.crearNuevoAccesorio(
                        faceShapeId = selectedId,
                        tipo = nuevoAccesorioTipo,
                        imageUri = selectedUri,
                        onSuccess = {
                            selectedImageUri = null
                            Log.d("ADMIN", "✅ Nuevo accesorio creado")
                        },
                        onError = { error ->
                            Log.e("ADMIN", "❌ Error creando accesorio: $error")
                        }
                    )
                }
            }
        }

    val previewImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri // Solo guarda para preview
    }


        // *** EFECTOS ***
    LaunchedEffect(Unit) {
        analisisModel.cargarTodasLasFormasFaciales()
    }

    LaunchedEffect(selectedId) {
        if (selectedId.isNotEmpty()) {
            val formaSeleccionada = todasLasFormas.find { it.id == selectedId }
            formaSeleccionada?.let { forma ->
                // Guardar valores originales
                originalDescripcion = forma.descripcion
                originalMaquillaje = forma.maquillaje
                originalCabello = forma.cabello
                originalAccesorios = forma.accesoriosDescripcion
                originalImagen = forma.imagen

                // Llenar campos editables
                editableDescripcion = forma.descripcion
                editableMaquillaje = forma.maquillaje
                editableCabello = forma.cabello
                editableAccesorios = forma.accesoriosDescripcion

                // *** CARGAR ACCESORIOS PARA EDICIÓN ***
                analisisModel.cargarAccesoriosParaEdicion(selectedId)
            }
        }
    }



    Column(modifier = modifier
        .fillMaxSize()
        .background(Background)
        .verticalScroll(scrollState)
        .padding(16.dp)
    ) {
        // *** HEADER ***
        Row(modifier = Modifier.fillMaxWidth().height(40.dp)) {
            Row(horizontalArrangement = Arrangement.Start) {
                IconButton(onClick = { navController.navigate("home") }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.ArrowBack,
                        contentDescription = "Atrás",
                        tint = Blue
                    )
                }
                TextButton(
                    contentPadding = PaddingValues(0.dp),
                    onClick = { navController.navigate("home") }
                ) {
                    Text(text = "Regresar", color = Blue, fontSize = 17.sp)
                }
            }
        }

        Spacer(modifier= Modifier.height(16.dp))

        Text(
            text = "Administración de Contenido",
            style = MaterialTheme.typography.headlineMedium,
            color= Blue,
        )

        Spacer(modifier= Modifier.height(16.dp))

        // *** SELECTOR DE ID ***
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                TextField(
                    value = selectedId,
                    onValueChange = {},
                    readOnly = true,
                    placeholder = { Text("Selecciona el tipo de cara a editar") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    enabled = !isLoading && !isUploadingImage
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    todasLasFormas.map { forma ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(forma.nombre)
                                    Text(
                                        text = forma.id,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                selectedId = forma.id
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // MOSTRAR ERROR SI EXISTE
        error?.let { errorMsg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = "Error: $errorMsg",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // *** CAMPOS DE EDICIÓN ***
        if (selectedId.isNotEmpty()) {
            val formaSeleccionada = todasLasFormas.find { it.id == selectedId }

            // SECCIÓN DE IMAGEN
            formaSeleccionada?.let { forma ->
                Card(
                    modifier = Modifier.fillMaxWidth().background(White).border(
                        width = 2.dp,
                        color = Blue,
                        shape = RoundedCornerShape(8.dp)
                    ),
                    elevation = CardDefaults.cardElevation(4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = White
                    )

                ) {
                    Column(modifier = Modifier.padding(16.dp)) {

                        // Mostrar imagen actual si existe
                        if (forma.imagen.isNotEmpty()) {
                            AsyncImage(
                                model = forma.imagen,
                                contentDescription = "Imagen de ${forma.nombre}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Botón para cambiar/agregar imagen
                        Button(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isUploadingImage && !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = Blue)
                        ) {
                            if (isUploadingImage) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White
                                    )
                                    Text("Subiendo imagen...", color = Color.White)
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                    Text(
                                        text = if (forma.imagen.isEmpty()) "Agregar Imagen" else "Cambiar Imagen",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // *** CAMPOS DE TEXTO ***
            TextField(
                value = editableDescripcion,
                onValueChange = { editableDescripcion = it },
                label = {
                    Text(
                        "Descripción",
                        fontSize = 16.sp,
                        color = Color(0xFF1976D2),
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                enabled = !isLoading && !isUploadingImage,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = White,
                    unfocusedContainerColor = Grey,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,

                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.DarkGray,
                    disabledTextColor = Color.DarkGray,
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = editableMaquillaje,
                onValueChange = { editableMaquillaje = it },
                label = {
                    Text(
                        "Consejos de Maquillaje",
                        fontSize = 16.sp,
                        color = Color(0xFF1976D2),
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                enabled = !isLoading && !isUploadingImage,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = White,
                    unfocusedContainerColor = Grey,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,

                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.DarkGray,
                    disabledTextColor = Color.DarkGray,
                )

            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = editableCabello,
                onValueChange = { editableCabello = it },
                label = {
                    Text(
                        "Consejos de Peinado",
                        fontSize = 16.sp,
                        color = Color(0xFF1976D2),
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                enabled = !isLoading && !isUploadingImage,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = White,
                    unfocusedContainerColor = Grey,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,

                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.DarkGray,
                    disabledTextColor = Color.DarkGray,
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = editableAccesorios,
                onValueChange = { editableAccesorios = it },
                label = {
                    Text(
                        "Descripción de Accesorios" +
                                "",
                        fontSize = 16.sp,
                        color = Color(0xFF1976D2),
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                enabled = !isLoading && !isUploadingImage,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = White,
                    unfocusedContainerColor = Grey,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,

                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.DarkGray,
                    disabledTextColor = Color.DarkGray,
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // BOTONES DE ACCIÓN
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // BOTÓN GUARDAR
                Button(
                    onClick = {
                        analisisModel.actualizarFormaFacial(
                            id = selectedId,
                            descripcion = editableDescripcion,
                            maquillaje = editableMaquillaje,
                            cabello = editableCabello,
                            accesorios = editableAccesorios
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue),
                    enabled = !isLoading && !isUploadingImage
                ) {
                    if (isLoading) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White
                            )
                            Text("Guardando...", color = White, textAlign = TextAlign.Center)
                        }
                    } else {
                        Text("Guardar Cambios", color = White, textAlign = TextAlign.Center)
                    }
                }

                // BOTÓN PREDETERMINADO
                OutlinedButton(
                    onClick = {
                        // Volver a valores predeterminados
                        editableDescripcion = originalDescripcion
                        editableMaquillaje = originalMaquillaje
                        editableCabello = originalCabello
                        editableAccesorios = originalAccesorios

                        if (originalImagen.isNotEmpty() && selectedId.isNotEmpty()) {
                            analisisModel.restaurarImagenOriginal(selectedId, originalImagen)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue),
                    enabled = !isLoading && !isUploadingImage
                ) {
                    Text("Predeterminado", color = White)
                }
            }
        }

        //EDICION ACCESORIOS
        if (selectedId.isNotEmpty()) {
            Spacer(modifier = Modifier.height(32.dp))

            // Separador visual
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 2.dp,
                color = Blue.copy(alpha = 0.3f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Título de sección
            Text(
                text = "Edición Accesorio",
                style = MaterialTheme.typography.headlineSmall,
                color = Blue,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Pestañas
            TabRow(
                selectedTabIndex = selectedAccesorioTab,
                containerColor = White,
                contentColor = Blue
            ) {
                Tab(
                    selected = selectedAccesorioTab == 0,
                    onClick = { analisisModel.setSelectedAccesorioTab(0) },
                    text = { Text("Edición") }
                )
                Tab(
                    selected = selectedAccesorioTab == 1,
                    onClick = { analisisModel.setSelectedAccesorioTab(1) },
                    text = { Text("Creación") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Error de accesorios si existe
            accesorioError?.let { errorMsg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = "Error: $errorMsg",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Contenido según tab seleccionada
            when (selectedAccesorioTab) {
                0 -> {
                    // TAB EDICIÓN
                    AccesoriosEdicionTab(
                        accesorios = accesoriosParaEdicion,
                        isLoading = isLoadingAccesorios,
                        isUploadingImage = isUploadingAccesorioImage,
                        onEditarImagen = { accesorio ->
                            editingAccesorioId = accesorio.id
                            imagePickerLauncher.launch("image/*")
                        },
                        onEditarTipo = { accesorio, nuevoTipo ->
                            analisisModel.actualizarAccesorio(
                                id = accesorio.id,
                                nuevoTipo = nuevoTipo
                            )
                        },
                        onEliminar = { accesorio ->
                            accesorioToDelete = accesorio
                            showDeleteDialog = true
                        }
                    )
                }
                1 -> AccesorioCreacionTab(
                    nuevoTipo = nuevoAccesorioTipo,
                    isUploading = isUploadingAccesorioImage,
                    selectedImageUri = selectedImageUri,
                    onTipoChange = { analisisModel.setNuevoAccesorioTipo(it) },
                    onSeleccionarImagen = {
                        previewImageLauncher.launch("image/*")
                    },
                    onCrear = {
                        selectedImageUri?.let { uri ->
                            analisisModel.crearNuevoAccesorio(
                                faceShapeId = selectedId,
                                tipo = nuevoAccesorioTipo,
                                imageUri = uri,
                                onSuccess = {
                                    selectedImageUri = null // Limpiar después de crear
                                    Log.d("ADMIN", "✅ Nuevo accesorio creado")
                                },
                                onError = { error ->
                                    Log.e("ADMIN", "❌ Error creando accesorio: $error")
                                }
                            )
                        }
                    }
                )
            }

        }
        }
    if (showDeleteDialog && accesorioToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                accesorioToDelete = null
            },
            title = { Text("¿Eliminar accesorio?") },
            text = {
                Text("Esta acción no se puede deshacer. El accesorio \"${accesorioToDelete!!.tipo}\" será eliminado permanentemente.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        accesorioToDelete?.let { accesorio ->
                            analisisModel.eliminarAccesorio(
                                id = accesorio.id,
                                onSuccess = {
                                    showDeleteDialog = false
                                    accesorioToDelete = null
                                },
                                onError = { error ->
                                    Log.e("ADMIN", "Error eliminando: $error")
                                    showDeleteDialog = false
                                    accesorioToDelete = null
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showDeleteDialog = false
                        accesorioToDelete = null
                    }
                ) {
                    Text("Cancelar", color = Blue)
                }
            }
        )
    }
}




@Composable
private fun AccesoriosEdicionTab(
    accesorios: List<AccesorioRecomendado>,
    isLoading: Boolean,
    isUploadingImage: Boolean,
    onEditarImagen: (AccesorioRecomendado) -> Unit,
    onEditarTipo: (AccesorioRecomendado, String) -> Unit,
    onEliminar: (AccesorioRecomendado) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {

        if (isLoading) {
            // Loading state
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Grey)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Blue
                    )
                    Text("Cargando accesorios...", color = Color.DarkGray)
                }
            }
        } else if (accesorios.isEmpty()) {
            // Empty state
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Grey.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, Blue.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No hay accesorios creados",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.DarkGray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ve a la pestaña \"Creación\" para agregar el primer accesorio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Lista de accesorios
            accesorios.forEachIndexed { index, accesorio ->
                AccesorioEdicionCard(
                    accesorio = accesorio,
                    isUploadingImage = isUploadingImage,
                    onEditarImagen = { onEditarImagen(accesorio) },
                    onEditarTipo = { nuevoTipo -> onEditarTipo(accesorio, nuevoTipo) },
                    onEliminar = { onEliminar(accesorio) }
                )

                if (index < accesorios.size - 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AccesorioEdicionCard(
    accesorio: AccesorioRecomendado,
    isUploadingImage: Boolean,
    onEditarImagen: () -> Unit,
    onEditarTipo: (String) -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editableTipo by remember(accesorio.id) { mutableStateOf(accesorio.tipo) }
    var isEditingTipo by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = Blue,
                shape = RoundedCornerShape(8.dp)
            ),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Header con tipo de accesorio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Accesorio: ${accesorio.tipo}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Blue,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ID: ${accesorio.id.take(8)}...",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Imagen actual
            if (accesorio.imagen.isNotEmpty()) {
                AsyncImage(
                    model = accesorio.imagen,
                    contentDescription = "Imagen de ${accesorio.tipo}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Botón cambiar imagen
            Button(
                onClick = onEditarImagen,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isUploadingImage,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                if (isUploadingImage) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White
                        )
                        Text("Subiendo imagen...", color = Color.White)
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Text(
                            text = if (accesorio.imagen.isEmpty()) "Agregar Imagen" else "Cambiar Imagen",
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Campo editable de tipo
            if (isEditingTipo) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = editableTipo,
                        onValueChange = { editableTipo = it },
                        label = { Text("Tipo de Accesorio", color= Blue) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = White,
                            unfocusedContainerColor = Grey,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            unfocusedTextColor = Grey,
                            focusedTextColor = Black
                        )
                    )
                    IconButton(
                        onClick = {
                            onEditarTipo(editableTipo)
                            isEditingTipo = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Guardar",
                            tint = Color.Green
                        )
                    }
                    IconButton(
                        onClick = {
                            editableTipo = accesorio.tipo
                            isEditingTipo = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancelar",
                            tint = Color.Red
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tipo: ${accesorio.tipo}",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { isEditingTipo = true }
                    ) {
                        Text("Editar", color = Blue)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Botón eliminar
            Button(
                onClick = onEliminar,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                enabled = !isUploadingImage
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Text("Eliminar Accesorio", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun AccesorioCreacionTab(
    nuevoTipo: String,
    isUploading: Boolean,
    selectedImageUri: Uri?,
    onTipoChange: (String) -> Unit,
    onSeleccionarImagen: () -> Unit,
    onCrear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = Blue,
                shape = RoundedCornerShape(8.dp)
            ),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Título
            Text(
                text = "Crear Nuevo Accesorio",
                style = MaterialTheme.typography.titleLarge,
                color = Blue,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Campo tipo
            TextField(
                value = nuevoTipo,
                onValueChange = onTipoChange,
                label = {
                    Text(
                        "Tipo de Accesorio",
                        fontSize = 16.sp,
                        color = Blue,
                        fontWeight = FontWeight.Bold
                    )
                },
                placeholder = { Text("Ej: Gafas, Aretes, Collares, etc.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isUploading,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = White,
                    unfocusedContainerColor = Grey,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.DarkGray,
                    disabledTextColor = Color.DarkGray,
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Selector de imagen con preview
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Grey.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, Blue.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    // Preview de imagen si está seleccionada
                    selectedImageUri?.let { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Vista previa",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "✅ Imagen seleccionada",
                            color = Color.Green,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Botón seleccionar imagen
                    Button(
                        onClick = onSeleccionarImagen,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isUploading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedImageUri != null) Color.Gray else Blue
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Text(
                                text = if (selectedImageUri != null) "Cambiar Imagen" else "Seleccionar Imagen",
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Botón CREAR
            Button(
                onClick = onCrear,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isUploading && nuevoTipo.isNotEmpty() && selectedImageUri != null,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                if (isUploading) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White
                        )
                        Text("Creando accesorio...", color = Color.White)
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Text("CREAR ACCESORIO", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Información
            if (nuevoTipo.isEmpty() || selectedImageUri == null) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Blue.copy(alpha = 0.1f)
                    )
                ) {
                    Text(
                        text = "Complete ambos campos: tipo e imagen",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Black,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
