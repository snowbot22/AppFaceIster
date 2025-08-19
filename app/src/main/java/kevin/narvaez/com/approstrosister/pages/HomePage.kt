package kevin.narvaez.com.approstrosister.pages

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import kevin.narvaez.com.approstrosister.AuthState
import kevin.narvaez.com.approstrosister.AuthViewModel
import kevin.narvaez.com.approstrosister.CameraPreviewViewModel
import kevin.narvaez.com.approstrosister.ui.theme.Blue
import kevin.narvaez.com.approstrosister.ui.theme.Grey
import kevin.narvaez.com.approstrosister.ui.theme.TextGrey
import kevin.narvaez.com.approstrosister.ui.theme.White

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomePage(
    modifier: Modifier = Modifier,
    navController: NavController,
    authViewModel: AuthViewModel,
    cameraPreviewViewModel: CameraPreviewViewModel
) {
    val authState = authViewModel.authState.observeAsState()
    val permissionState = rememberPermissionState(permission = Manifest.permission.CAMERA)

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            cameraPreviewViewModel.onImageSelectedFromGallery(selectedUri) { imageUri ->
                navController.navigate("resultPage")
            }
        }
    }

    LaunchedEffect(authState.value, Unit) {
        permissionState.launchPermissionRequest()
        when(authState.value){
            is AuthState.Unauthenticated -> navController.navigate("login")
            else -> Unit
        }
    }

    if(permissionState.status.isGranted){
        CameraPreviewContent(
            navController= navController,
            viewModel = cameraPreviewViewModel,
            authViewModel = authViewModel, // ← CAMBIO: pasar la instancia correctamente
            modifier = modifier,
            onGalleryClick = { galleryLauncher.launch("image/*") },
            onPhotoTaken = { uri ->
                cameraPreviewViewModel.setCurrentImageUri(uri)
                navController.navigate("resultPage")
            }
        )
    } else {
        val context = LocalContext.current
        Column(
            modifier = modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .background(
                    Grey
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val textToShow = when {
                permissionState.status.shouldShowRationale -> {
                    "Se necesita el permiso de cámara para el reconocimiento facial. Por favor, otórgalo."
                }
                else -> "El permiso de cámara está bloqueado. Ve a configuración para habilitarlo."
            }

            Text(textToShow, textAlign = TextAlign.Center, color = Blue)
            Spacer(Modifier.height(16.dp))
            if(permissionState.status.shouldShowRationale){
                Button(
                    onClick = {
                        permissionState.launchPermissionRequest()
                    }, colors = ButtonDefaults.buttonColors(
                        containerColor = Blue,
                        disabledContentColor = Blue,
                        disabledContainerColor = TextGrey
                    )
                ) {
                    Text("Otorgar permisos", color = White)
                }
            } else {
                Button(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        intent.data = Uri.fromParts("package", context.packageName, null)
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Blue,
                        disabledContentColor = Blue,
                        disabledContainerColor = TextGrey
                    )
                ) {
                    Text("Abrir configuración", color = Blue)
                }
            }
        }
    }
}

@Composable
fun CameraPreviewContent(
    viewModel: CameraPreviewViewModel,
    authViewModel: AuthViewModel,
    modifier: Modifier = Modifier,
    navController: NavController,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onGalleryClick: () -> Unit,
    onPhotoTaken: (Uri) -> Unit
) {
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val isCapturing by viewModel.isCapturing.collectAsStateWithLifecycle()
    val isFrontCamera by viewModel.currentCameraSelector.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(lifecycleOwner) {
        viewModel.bindToCamera(context.applicationContext, lifecycleOwner)
    }

    Box(modifier = modifier.fillMaxSize()) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Overlay superior
        TopCameraOverlay(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            isFrontCamera = viewModel.isFrontCamera(),
            isAdmin = authViewModel.isCurrentUserAdmin(),
            onLogoutClick = {
                authViewModel.signout()
            },
            onConfigsClick = {
                navController.navigate("administrationPage")
            }
        )

        // Overlay inferior
        BottomCameraOverlay(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            isCapturing = isCapturing,
            onGalleryClick = onGalleryClick,
            onCaptureClick = {
                viewModel.takePhoto(
                    context = context,
                    onImageCaptured = { uri ->
                        onPhotoTaken(uri)
                    },
                    onError = { exception ->
                        println("Error capturing photo: ${exception.message}")
                    }
                )
            },
            onSwitchCamera = {
                viewModel.switchCamera()
            }
        )

        // Loading overlay cuando está capturando
        if (isCapturing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
fun TopCameraOverlay(
    modifier: Modifier = Modifier,
    isFrontCamera: Boolean,
    isAdmin: Boolean,
    onConfigsClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Row(
        modifier = modifier
            .background(
                Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        // Botón de configuración (izquierda)
        if (isAdmin) {
            IconButton(
                onClick = {
                    onConfigsClick()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Configuración",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            // Spacer para mantener el layout balanceado
            Spacer(modifier = Modifier.size(48.dp))
        }

        // Sección central con indicador de cámara y título
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Reconocimiento Facial",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (isFrontCamera) "Frontal" else "Trasera",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
        }

        IconButton(
            onClick = onLogoutClick
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = "Cerrar sesión",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun BottomCameraOverlay(
    modifier: Modifier = Modifier,
    isCapturing: Boolean,
    onGalleryClick: () -> Unit,
    onCaptureClick: () -> Unit,
    onSwitchCamera: () -> Unit
) {
    Row(
        modifier = modifier
            .background(
                Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Botón de galería
        IconButton(
            onClick = onGalleryClick,
            enabled = !isCapturing
        ) {
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = "Galería",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        // Botón principal de captura
        IconButton(
            onClick = onCaptureClick,
            enabled = !isCapturing,
            modifier = Modifier
                .background(
                    if (isCapturing) Color.Gray else Color.White,
                    CircleShape
                )
                .size(64.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Capturar",
                tint = Color.Black,
                modifier = Modifier.size(32.dp)
            )
        }

        // Botón de cambiar cámara
        IconButton(
            onClick = onSwitchCamera,
            enabled = !isCapturing
        ) {
            Icon(
                imageVector = Icons.Default.FlipCameraAndroid,
                contentDescription = "Cambiar cámara",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}