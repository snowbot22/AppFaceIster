// *** CREAR ARCHIVO: MainRepository.kt ***
package kevin.narvaez.com.approstrosister.repository

import android.net.Uri
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kevin.narvaez.com.approstrosister.AccesorioRecomendado
import kevin.narvaez.com.approstrosister.FaceShapeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

class MainRepository {
    // *** FIREBASE INSTANCES ***
    private val db = FirebaseFirestore.getInstance("faces")
    private val storage = FirebaseStorage.getInstance()
    private val storageRef = storage.reference

    // *** FIRESTORE OPERATIONS ***
    suspend fun getFaceShapeInfo(faceShapeId: String): Result<FaceShapeInfo> =
        withContext(Dispatchers.IO) {
            try {
                Log.d("REPOSITORY", "🔄 Obteniendo info de: $faceShapeId")

                val doc = db.collection("face_shapes")
                    .document(faceShapeId)
                    .get()
                    .await()

                val faceShapeInfo = doc.toObject(FaceShapeInfo::class.java)
                    ?: throw Exception("Forma facial no encontrada")

                Log.d("REPOSITORY", "✅ Info obtenida: ${faceShapeInfo.nombre}")
                Result.success(faceShapeInfo.copy(id = doc.id))
            } catch (e: Exception) {
                Log.e("REPOSITORY", "❌ Error obteniendo info: ${e.message}", e)
                Result.failure(e)
            }
        }

    suspend fun getAccesoriosByFaceShape(faceShapeId: String): Result<List<AccesorioRecomendado>> =
        withContext(Dispatchers.IO) {
            try {
                Log.d("REPOSITORY", "🔄 Obteniendo accesorios para: $faceShapeId")

                val snapshot = db.collection("accesorios_recomendados")
                    .whereEqualTo("faceShapeId", faceShapeId)
                    .get()
                    .await()

                val accesorios = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(AccesorioRecomendado::class.java)?.copy(id = doc.id)
                }

                Log.d("REPOSITORY", "✅ ${accesorios.size} accesorios encontrados")
                Result.success(accesorios)
            } catch (e: Exception) {
                Log.e("REPOSITORY", "❌ Error obteniendo accesorios: ${e.message}", e)
                Result.failure(e)
            }
        }

    suspend fun getAllFaceShapes(): Result<List<FaceShapeInfo>> =
        withContext(Dispatchers.IO) {
            try {
                Log.d("REPOSITORY", "🔄 Obteniendo todas las formas faciales...")

                val snapshot = db.collection("face_shapes").get().await()

                val faceShapes = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FaceShapeInfo::class.java)?.copy(id = doc.id)
                }

                Log.d("REPOSITORY", "✅ ${faceShapes.size} formas faciales encontradas")
                Result.success(faceShapes)
            } catch (e: Exception) {
                Log.e("REPOSITORY", "❌ Error obteniendo formas: ${e.message}", e)
                Result.failure(e)
            }
        }

    // *** ACTUALIZAR DATOS ***
    suspend fun updateFaceShape(
        id: String,
        updates: Map<String, Any>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d("REPOSITORY", "🔄 Actualizando forma facial: $id")

            db.collection("face_shapes")
                .document(id)
                .update(updates)
                .await()

            Log.d("REPOSITORY", "✅ Forma facial actualizada exitosamente")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error actualizando: ${e.message}", e)
            Result.failure(e)
        }
    }

    // *** FIREBASE STORAGE OPERATIONS ***
    suspend fun uploadImageAndGetUrl(
        imageUri: Uri,
        folder: String = "rostros",
        fileName: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val finalFileName = fileName ?: "${UUID.randomUUID()}.jpg"
            val imageRef = storageRef.child("$folder/$finalFileName")

            Log.d("REPOSITORY", "🔄 Subiendo imagen: $finalFileName")

            // Subir archivo
            imageRef.putFile(imageUri).await()

            // Obtener URL de descarga
            val downloadUrl = imageRef.downloadUrl.await()

            Log.d("REPOSITORY", "✅ Imagen subida exitosamente: $downloadUrl")
            Result.success(downloadUrl.toString())

        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error subiendo imagen: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteImage(imageUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d("REPOSITORY", "🔄 Eliminando imagen: $imageUrl")

            val imageRef = storage.getReferenceFromUrl(imageUrl)
            imageRef.delete().await()

            Log.d("REPOSITORY", "✅ Imagen eliminada exitosamente")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error eliminando imagen: ${e.message}", e)
            Result.failure(e)
        }
    }

    // *** OPERACIONES COMBINADAS ***
    suspend fun updateFaceShapeWithImage(
        id: String,
        imageUri: Uri,
        otherUpdates: Map<String, Any> = emptyMap()
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            // 1. Subir imagen
            val imageUrl = uploadImageAndGetUrl(
                imageUri = imageUri,
                folder = "face_shapes",
                fileName = "${id}_image.jpg"
            ).getOrThrow() // ← Lanza excepción si falla

            // 2. Actualizar Firestore
            val allUpdates = otherUpdates + ("imagen" to imageUrl)
            updateFaceShape(id, allUpdates).getOrThrow() // ← Lanza excepción si falla

            // 3. Retornar éxito
            Result.success(imageUrl)

        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error en operación combinada: ${e.message}", e)
            Result.failure(e)
        }
    }

    //Funciones manipulacion Accesorios
    // *** OPERACIONES ESPECÍFICAS PARA ACCESORIOS ***

    suspend fun getAccesoriosForEdit(faceShapeId: String): Result<List<AccesorioRecomendado>> =
        withContext(Dispatchers.IO) {
            try {
                Log.d("REPOSITORY", "🔄 Obteniendo accesorios para edición: $faceShapeId")

                val snapshot = db.collection("accesorios_recomendados")
                    .whereEqualTo("faceShapeId", faceShapeId)
                    .get()
                    .await()

                val accesorios = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(AccesorioRecomendado::class.java)?.copy(id = doc.id)
                }

                Log.d("REPOSITORY", "✅ ${accesorios.size} accesorios para edición encontrados")
                Result.success(accesorios)
            } catch (e: Exception) {
                Log.e("REPOSITORY", "❌ Error obteniendo accesorios para edición: ${e.message}", e)
                Result.failure(e)
            }
        }

    suspend fun updateAccesorio(
        id: String,
        updates: Map<String, Any>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d("REPOSITORY", "🔄 Actualizando accesorio: $id")

            db.collection("accesorios_recomendados")
                .document(id)
                .update(updates)
                .await()

            Log.d("REPOSITORY", "✅ Accesorio actualizado exitosamente: $id")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error actualizando accesorio: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteAccesorio(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d("REPOSITORY", "🔄 Eliminando accesorio: $id")

            // Primero obtener el documento para ver si tiene imagen
            val doc = db.collection("accesorios_recomendados")
                .document(id)
                .get()
                .await()

            val accesorio = doc.toObject(AccesorioRecomendado::class.java)

            // Si tiene imagen, eliminarla primero
            if (accesorio?.imagen?.isNotEmpty() == true) {
                try {
                    deleteImage(accesorio.imagen).getOrThrow()
                    Log.d("REPOSITORY", "✅ Imagen del accesorio eliminada")
                } catch (e: Exception) {
                    Log.w("REPOSITORY", "⚠️ No se pudo eliminar la imagen: ${e.message}")
                    // Continuamos aunque no se pueda eliminar la imagen
                }
            }

            // Eliminar documento de Firestore
            db.collection("accesorios_recomendados")
                .document(id)
                .delete()
                .await()

            Log.d("REPOSITORY", "✅ Accesorio eliminado exitosamente: $id")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error eliminando accesorio: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun createAccesorio(accesorio: AccesorioRecomendado): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                Log.d("REPOSITORY", "🔄 Creando nuevo accesorio para: ${accesorio.faceShapeId}")

                val docRef = db.collection("accesorios_recomendados")
                    .add(accesorio)
                    .await()

                val nuevoId = docRef.id
                Log.d("REPOSITORY", "✅ Accesorio creado exitosamente: $nuevoId")
                Result.success(nuevoId)
            } catch (e: Exception) {
                Log.e("REPOSITORY", "❌ Error creando accesorio: ${e.message}", e)
                Result.failure(e)
            }
        }

    // *** OPERACIONES COMBINADAS PARA ACCESORIOS ***

    suspend fun updateAccesorioWithImage(
        id: String,
        imageUri: Uri,
        otherUpdates: Map<String, Any> = emptyMap()
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d("REPOSITORY", "🔄 Actualizando accesorio con imagen: $id")

            // 1. Subir nueva imagen
            val imageUrl = uploadImageAndGetUrl(
                imageUri = imageUri,
                folder = "accesorios",
                fileName = "${id}_accesorio.jpg"
            ).getOrThrow()

            // 2. Actualizar Firestore con nueva imagen y otros datos
            val allUpdates = otherUpdates + ("imagen" to imageUrl)
            updateAccesorio(id, allUpdates).getOrThrow()

            Log.d("REPOSITORY", "✅ Accesorio actualizado con imagen exitosamente")
            Result.success(imageUrl)

        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error actualizando accesorio con imagen: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun createAccesorioWithImage(
        accesorio: AccesorioRecomendado,
        imageUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d("REPOSITORY", "🔄 Creando accesorio con imagen")

            // 1. Crear documento primero para obtener ID
            val nuevoId = createAccesorio(accesorio).getOrThrow()

            // 2. Subir imagen usando el nuevo ID
            val imageUrl = uploadImageAndGetUrl(
                imageUri = imageUri,
                folder = "accesorios",
                fileName = "${nuevoId}_accesorio.jpg"
            ).getOrThrow()

            // 3. Actualizar documento con la URL de la imagen
            updateAccesorio(nuevoId, mapOf("imagen" to imageUrl)).getOrThrow()

            Log.d("REPOSITORY", "✅ Accesorio creado con imagen exitosamente: $nuevoId")
            Result.success(nuevoId)

        } catch (e: Exception) {
            Log.e("REPOSITORY", "❌ Error creando accesorio con imagen: ${e.message}", e)
            Result.failure(e)
        }
    }

}