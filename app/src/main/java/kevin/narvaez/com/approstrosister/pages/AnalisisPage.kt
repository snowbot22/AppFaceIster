package kevin.narvaez.com.approstrosister.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kevin.narvaez.com.approstrosister.FaceMeshResultViewModel
import kevin.narvaez.com.approstrosister.AnalisisModel
import kevin.narvaez.com.approstrosister.AccesorioRecomendado
import kevin.narvaez.com.approstrosister.FaceShapeInfo
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import kevin.narvaez.com.approstrosister.ui.theme.Blue
import kevin.narvaez.com.approstrosister.ui.theme.Pink

@Composable
fun AnalysisPage(
    modifier: Modifier = Modifier,
    navController: NavController,
    faceMeshResultViewModel: FaceMeshResultViewModel,
    analisisModel: AnalisisModel
) {
    // Estados del análisis facial
    val faceShape by faceMeshResultViewModel.faceShape.collectAsStateWithLifecycle()
    val faceAnalysisData by faceMeshResultViewModel.faceAnalysisData.collectAsStateWithLifecycle()
    val isProcessingResults by faceMeshResultViewModel.isProcessingResults.collectAsStateWithLifecycle()

    // Estados del modelo de análisis
    val faceShapeInfo by analisisModel.faceShapeInfo.collectAsStateWithLifecycle()
    val accesorios by analisisModel.accesorios.collectAsStateWithLifecycle()
    val isLoadingAnalisis by analisisModel.isLoading.collectAsStateWithLifecycle()
    val error by analisisModel.error.collectAsStateWithLifecycle()

    // Cargar análisis cuando cambie la forma facial
    LaunchedEffect(faceShape) {
        faceShape?.let { shape ->
            Log.d("AnalysisPage", "🔄 Iniciando análisis para: $shape")
            analisisModel.loadAnalisisCompleto(shape)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFf5f5f5f5),
                        Color(0xFFf5f5f5f5)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            AnalysisHeader(
                onBackClick = {
                    analisisModel.clearData()
                    navController.popBackStack()
                }
            )

            // Contenido principal
            if (isProcessingResults || isLoadingAnalisis) {
                LoadingAnalysisComplete()
            } else if (error != null) {
                ErrorAnalysis(error = error!!)
            } else if (faceShapeInfo != null) {
                val faceShapeData = faceShapeInfo!!

                // CONTENIDO EN EL ORDEN ESPECÍFICO
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (accesorios.isNotEmpty()) {
                        item {
                            AccesoriosSection(accesorios = accesorios)
                        }
                    }


                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Imagen
                            AsyncImage(
                                model = faceShapeData.imagen,
                                contentDescription = "Forma ${faceShapeData.nombre}",
                                modifier = Modifier
                                    .width(200.dp)
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Nombre
                            Text(
                                text = faceShapeData.nombre,
                                color = Pink,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Descripción
                            Text(
                                text = faceShapeData.descripcion,
                                color = Pink,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Cabello
                            Text(
                                text = faceShapeData.cabello,
                                color = Color.Black,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Accesorios
                            Text(
                                text = faceShapeData.accesoriosDescripcion,
                                color = Color.Black,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Maquillaje
                            Text(
                                text = faceShapeData.maquillaje,
                                color = Color.Black,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            } else {
                NoAnalysisDataComplete()
            }
        }
    }
}

// *** HEADER ***
@Composable
fun AnalysisHeader(
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Volver",
                tint = Blue,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = "Análisis Facial Completo",
                color = Blue,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tu estilo personalizado",
                color = Blue,
                fontSize = 14.sp
            )
        }
    }
}

// SECCIÓN DE ACCESORIOS - DISEÑO MOSAICO
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccesoriosSection(accesorios: List<AccesorioRecomendado>) {
    val totalElementos = accesorios.size + 1
    val necesitaElementoVacio = totalElementos % 2 != 0

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 2
    ) {
        // Card de texto como primer elemento
        Card(
            modifier = Modifier
                .fillMaxWidth(0.48f)
                .aspectRatio(1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent // Fondo transparente
            )
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally, // Centrar horizontalmente
                verticalArrangement = Arrangement.Center // Centrar verticalmente
            ) {
                Text(
                    text = "ARTICULOS QUE",
                    color = Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center, // Centrar texto
                    lineHeight = 14.sp
                )

                Text(
                    text = "PUEDES USAR",
                    color = Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, // Centrar texto
                    lineHeight = 14.sp,
                    fontStyle = FontStyle.Italic
                )
            }
        }

        // Los accesorios
        accesorios.forEach { accesorio ->
            AccesorioCard(
                accesorio = accesorio,
                modifier = Modifier.fillMaxWidth(0.48f) // Mismo porcentaje fijo
            )
        }

        // Agregar elemento invisible si es necesario
        if (necesitaElementoVacio) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth(0.48f)
                    .aspectRatio(1f)
            )
        }
    }
}

@Composable
fun AccesorioCard(
    accesorio: AccesorioRecomendado,
    modifier: Modifier = Modifier
) {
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
        modifier = modifier.aspectRatio(1f),
        colors = CardDefaults.cardColors(containerColor = randomColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        AsyncImage(
            model = accesorio.imagen,
            contentDescription = accesorio.tipo,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

// *** ESTADOS DE CARGA Y ERROR ***
@Composable
fun LoadingAnalysisComplete() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(48.dp),
                strokeWidth = 4.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Cargando análisis completo...",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                "Obteniendo recomendaciones personalizadas",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun ErrorAnalysis(error: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text("❌", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Error en el análisis",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                error,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun NoAnalysisDataComplete() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text("🤔", fontSize = 64.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "No hay datos de análisis",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Toma una foto primero para analizar tu rostro",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
