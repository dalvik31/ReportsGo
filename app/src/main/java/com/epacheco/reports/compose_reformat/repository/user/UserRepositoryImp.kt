package com.epacheco.reports.compose_reformat.repository.user

import android.net.Uri
import androidx.core.net.toUri
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.repository.user.UserRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import javax.inject.Inject

class UserRepositoryImp @Inject constructor(
    private val auth: Auth,
    private val storage: Storage,
) : UserRepository {
    override suspend fun uploadProfileImage(imageFile: File): Resource<Uri> {
        return try {
            val userId = auth.currentUserOrNull()?.id
                ?: return Resource.Failure(Exception("Sin sesión"))

            val path = "$userId/$userId.jpg"
            val bytes = imageFile.readBytes()

            withContext(Dispatchers.IO) {
                // supabase-kt no tiene upsert: borrar primero y subir
                // después. Si es la primera foto, el borrado falla y se
                // ignora. Sin la política DELETE del SQL, la subida da 409.
                runCatching { storage.from(BUCKET).delete(listOf(path)) }
                storage.from(BUCKET).upload(path, bytes)

                // Anti-caché: la URL es la misma en cada reemplazo, así
                // Coil y el CDN muestran la foto nueva.
                val url = "${storage.from(BUCKET).publicUrl(path)}?t=${System.currentTimeMillis()}"

                auth.updateUser {
                    data = buildJsonObject { put("avatar_url", url) }
                }

                imageFile.delete()
                Resource.Success(url.toUri())
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Failure(e)
        }
    }

    companion object {
        const val BUCKET = "Profile Images"
    }
}