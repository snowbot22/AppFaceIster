package kevin.narvaez.com.approstrosister.pages

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kevin.narvaez.com.approstrosister.AuthViewModel
import kevin.narvaez.com.approstrosister.CameraPreviewViewModel
import kevin.narvaez.com.approstrosister.FaceMeshResultViewModel
import kevin.narvaez.com.approstrosister.FaceMeshOverlay
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import kevin.narvaez.com.approstrosister.AccesorioRecomendado
import kevin.narvaez.com.approstrosister.AnalisisModel
import kevin.narvaez.com.approstrosister.AuthState

@Composable
fun ResultPage(
    modifier: Modifier = Modifier,
    navController: NavController,
    cameraPreviewViewModel: CameraPreviewViewModel,
    faceMeshResultViewModel: FaceMeshResultViewModel,
    authViewModel: AuthViewModel,
    analisisModel: AnalisisModel
) {

    val accesoriosLimitados by analisisModel.accesoriosLimitados.collectAsStateWithLifecycle()
    val isLoadingLimitados by analisisModel.isLoadingLimitados.collectAsStateWithLifecycle()


    val authState = authViewModel.authState.observeAsState()
    val currentImageUri by cameraPreviewViewModel.currentImageUri.collectAsStateWithLifecycle()
    val faceAnalysisData by faceMeshResultViewModel.faceAnalysisData.collectAsStateWithLifecycle()

    val mediaPipeResultBundle by cameraPreviewViewModel.mediaPipeResultBundle.collectAsStateWithLifecycle()
    val isProcessingImage by cameraPreviewViewModel.isProcessingImage.collectAsStateWithLifecycle()

    // Estados del FaceMeshResultViewModel (simplificados)
    val faceCount by faceMeshResultViewModel.faceCount.collectAsStateWithLifecycle()
    val detectionInfo by faceMeshResultViewModel.detectionInfo.collectAsStateWithLifecycle()
    val isProcessingResults by faceMeshResultViewModel.isProcessingResults.collectAsStateWithLifecycle()

    // Variables para el Canvas
    var canvasWidth by remember { mutableFloatStateOf(0f) }
    var canvasHeight by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(faceAnalysisData) {
        faceAnalysisData?.let { data ->
            Log.d("ResultPage", "Cargando accesorios limitados para: ${data.faceShape}")
            analisisModel.loadAccesoriosLimitados(data.faceShape)
        }
    }

    LaunchedEffect(authState.value) {
        when(authState.value) {
            is AuthState.Unauthenticated -> navController.navigate("login")
            else -> Unit
        }
    }


    // Procesar ResultBundle
    LaunchedEffect(mediaPipeResultBundle) {
        mediaPipeResultBundle?.let { resultBundle ->
            val facesCount = resultBundle.result.faceLandmarks().size
            Log.d("ResultPage", "🔍 Detectados: $facesCount rostros")
            faceMeshResultViewModel.processMediaPipeResults(resultBundle)
        } ?: run {
            faceMeshResultViewModel.clearResults()
        }
    }


    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Imagen de fondo
        currentImageUri?.let { uri ->
            AsyncImage(
                model = uri,
                contentDescription = "Imagen capturada",
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coordinates ->
                        canvasWidth = coordinates.size.width.toFloat()
                        canvasHeight = coordinates.size.height.toFloat()
                        Log.d("ResultPage", "Canvas dimensiones: ${canvasWidth} x ${canvasHeight}")
                    },
                contentScale = ContentScale.Fit
            )
        }

        //  Usar FaceMeshOverlay con ResultBundle ***
        if (mediaPipeResultBundle != null && canvasWidth > 0 && canvasHeight > 0) {
            FaceMeshOverlay(
                resultBundle = mediaPipeResultBundle,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Loading overlay
        if (isProcessingImage || isProcessingResults) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isProcessingImage) "Procesando con MediaPipe..." else "Analizando rostros...",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Overlay superior
        TopResultOverlay(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            detectionInfo = detectionInfo,
            faceCount = faceCount,
            resultBundle = mediaPipeResultBundle,
            onBackClick = {
                cameraPreviewViewModel.clearCurrentImage()
                faceMeshResultViewModel.clearResults()
                navController.navigate("home")
            },
            onLogoutClick = {
                 authViewModel.signout()
            },
            isAdmin = authViewModel.isCurrentUserAdmin()
            ,
            onSettingsClick = {
                authViewModel.signout()
            }
        )


        // Overlay inferior
        BottomResultOverlay(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            navController = navController,
            hasAnalysisData = faceAnalysisData != null,
            accesoriosLimitados = accesoriosLimitados,
            isLoadingLimitados = isLoadingLimitados
        )

    }
}

@Composable
fun TopResultOverlay(
    modifier: Modifier = Modifier,
    detectionInfo: String,
    faceCount: Int,
    resultBundle: kevin.narvaez.com.approstrosister.MediaPipeResultBundle?,
    isAdmin: Boolean,
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onSettingsClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .background(
                Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // SECCIÓN IZQUIERDA: Botones de navegación
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Botón de regresar
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // SECCIÓN DERECHA
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if(isAdmin){
                // Botón de configuración
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Configuración",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            else {
                // Spacer para mantener el layout balanceado
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Botón de logout
            IconButton(onClick = onLogoutClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Cerrar sesión",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun BottomResultOverlay(
    modifier: Modifier = Modifier,
    navController: NavController,
    hasAnalysisData: Boolean = false,
    accesoriosLimitados: List<AccesorioRecomendado> = emptyList(),
    isLoadingLimitados: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (hasAnalysisData) {
            Column (modifier = Modifier.fillMaxWidth(0.8f).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.3f)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                // 1. Texto "Especiales para ti"
                Text(
                    text = "Especiales para ti",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                // 2. Spacer
                Spacer(modifier = Modifier.height(12.dp))

                // 3. Las 3 cards en un Row (con loading)
                if (isLoadingLimitados) {
                    // Loading state
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(
                                        Color.Gray.copy(alpha = 0.3f),
                                        RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }
                } else {
                    // Mostrar accesorios o placeholders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(3) { index ->
                            if (index < accesoriosLimitados.size) {
                                AccesorioCardSmall(accesorio = accesoriosLimitados[index])
                            } else {
                                // Placeholder si no hay suficientes accesorios
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .background(
                                            Color.Gray.copy(alpha = 0.3f),
                                            RoundedCornerShape(8.dp)
                                        )
                                )
                            }
                        }
                    }
                }

                // 4. Spacer
                Spacer(modifier = Modifier.height(12.dp))

                // 5. Botón "Ver todas las recomendaciones"
                Button(
                    onClick = { navController.navigate("analisisPage") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Ver todas las recomendaciones",
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}


@Composable
fun AccesorioCardSmall(accesorio: AccesorioRecomendado) {
    val randomColor = remember {
        listOf(
            Color(0xFFFFB3BA),
            Color(0xFFFFDFBA),
            Color(0xFFFFFFBA),
            Color(0xFFBAFFC9),
            Color(0xFFBAE1FF),
            Color(0xFFE1BAFF),
            Color(0xFFFFC1CC),
            Color(0xFFFFE5B4)
        ).random()
    }

    Card(
        modifier = Modifier.size(50.dp),
        colors = CardDefaults.cardColors(containerColor = randomColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        AsyncImage(
            model = accesorio.imagen,
            contentDescription = accesorio.tipo,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    } }

