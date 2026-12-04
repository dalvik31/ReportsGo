package com.epacheco.reports.compose_reformat.repository.products

import android.net.Uri
import androidx.core.net.toUri
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.products.Product
import com.epacheco.reports.compose_reformat.model.products.supabase.ProductDto
import com.epacheco.reports.compose_reformat.model.products.supabase.toDomain
import com.epacheco.reports.compose_reformat.model.products.supabase.toDto
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.UploadOptionBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject


class ProductsRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val storage: Storage,
    private val auth: Auth
) : ProductsRepository {



    companion object {
        /**
         * ⚠️ CONFIRMAR ANTES DE COMPILAR: nombre EXACTO del bucket de imágenes
         * en el dashboard de Supabase (Storage). El código anterior usaba
         * "Product%20Image" (el nombre ya codificado para URL), lo cual es
         * incorrecto: aquí va el nombre real tal como aparece en el dashboard,
         * sin codificar (lo más probable es que sea "Product Image").
         * Si se llama distinto, cambia SOLO esta constante.
         */
        const val BUCKET_PRODUCTS = "Product Image"

        private const val TABLE_PRODUCTS = "products"
    }

    private suspend fun currentUserId(): String =
        auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("No hay sesión activa en Supabase")

    override suspend fun getProductsById(productId: String?): Resource<Product> {
        return try {
            val uid = currentUserId()
            val dto = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_PRODUCTS).select {
                    filter {
                        eq("id", productId ?: "")
                        eq("user_id", uid)
                    }
                }.decodeSingleOrNull<ProductDto>()
            }
            // Paridad con Firebase: si no existe, era un NPE -> Failure.
            if (dto != null) Resource.Success(dto.toDomain())
            else Resource.Failure(NoSuchElementException("Producto no encontrado: $productId"))
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun getProductsByName(productName: String?): Resource<List<Product>> {
        return try {
            val uid = currentUserId()
            val query = (productName ?: "").lowercase()
            val dtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_PRODUCTS).select {
                    filter {
                        eq("user_id", uid)
                        // Búsqueda por prefijo sobre el nombre en minúsculas,
                        // igual que en Firebase (startAt(q) / endAt(q + \uf8ff)).
                        // Con query vacío lista todo, como hace ProductsViewModel.
                        ilike("name", "$query%")
                    }
                    order("date", Order.DESCENDING)
                }.decodeList<ProductDto>()
            }
            Resource.Success(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            // Paridad con Firebase: las búsquedas por nombre no propagan el
            // error, devuelven lista vacía.
            Resource.Success(emptyList())
        }
    }

    override suspend fun uploadProductImage(
        imageFile: File,
        nameImgToReplace: String?
    ): Resource<Uri> {
        return try {
            val uid = currentUserId()
            val path = resolveImagePath(nameImgToReplace, uid)
            val publicUrl = withContext(Dispatchers.IO) {
                if (nameImgToReplace != null) {
                    // Al reemplazar se borra primero el archivo viejo y luego
                    // se sube el nuevo con el mismo nombre: la URL del
                    // producto no cambia y no quedan imágenes huérfanas.
                    // Requiere la política DELETE "products_delete_own_images"
                    // en storage.objects (ver LEEME). Si el borrado falla, el
                    // error se muestra tal cual: sin borrar, la subida daría
                    // 409 "The resource already exists".
                    storage.from(BUCKET_PRODUCTS).delete(listOf(path))
                }
                storage.from(BUCKET_PRODUCTS)
                    .upload(path, imageFile.readBytes())
                // publicUrl() ya devuelve la URL completa: NO anteponer nada.
                storage.from(BUCKET_PRODUCTS).publicUrl(path)
            }
            // Paridad con Firebase: el archivo local se borra tras subir.
            imageFile.delete()
            // La URL es la misma que antes del reemplazo (mismo nombre de
            // archivo), así que Coil y el CDN seguirían mostrando la foto
            // vieja cacheada. El parámetro anti-caché cambia la URL en cada
            // reemplazo y obliga a descargar la foto nueva. resolveImagePath()
            // ya quita el "?..." en el próximo reemplazo, así que no afecta
            // nada.
            Resource.Success("$publicUrl?t=${System.currentTimeMillis()}".toUri())
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Failure(e)
        }
    }

    override suspend fun updateProduct(product: Product): Resource<Any> {
        return try {
            val uid = currentUserId()
            val dto = product.toDto(uid)
            withContext(Dispatchers.IO) {
                // Update con sets explícitos (no se serializa el DTO entero)
                // para no tocar id ni user_id.
                postgrest.from(TABLE_PRODUCTS).update({
                    set("name", dto.name)
                    set("description", dto.description)
                    set("type", dto.type)
                    set("pricebuy", dto.priceBuy)
                    set("price", dto.price)
                    set("code", dto.code)
                    set("size", dto.size)
                    set("size_numeric", dto.sizeNumeric)
                    set("color", dto.color)
                    set("color_code", dto.colorCode)
                    set("stock", dto.stock)
                    set("image", dto.image)
                    set("date", dto.date.toString())
                }) {
                    filter {
                        eq("id", product.productId)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun updateStockProduct(
        productId: String,
        newStock: Int
    ): Resource<Any> {
        return try {
            val uid = currentUserId()
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_PRODUCTS).update({
                    set("stock", newStock)
                }) {
                    filter {
                        eq("id", productId)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun createProduct(product: Product): Resource<Any> {
        return try {
            val uid = currentUserId()
            // toDto genera el UUID del id y guarda el id viejo (millis) en
            // legacy_id. user_id se pone siempre desde la sesión.
            val dto = product.toDto(uid)
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_PRODUCTS).insert(dto)
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun deleteProduct(productId: String): Resource<Any> {
        return try {
            val uid = currentUserId()
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_PRODUCTS).delete {
                    filter {
                        eq("id", productId)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun deleteImgProduct(imgName: String?): Resource<Any> {
        return try {
            if (imgName.isNullOrBlank()) return Resource.Success(Any())
            val uid = currentUserId()
            // imgName viene de getNameProductImage(): solo el nombre del archivo.
            // La ruta en el bucket es "<uid>/<nombre>".
            val path = if (imgName.contains("/")) imgName else "$uid/$imgName"
            withContext(Dispatchers.IO) {
                storage.from(BUCKET_PRODUCTS).delete(listOf(path))
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            // Nota: las imágenes viejas viven en Firebase Storage, no en este
            // bucket; si la imagen no existe aquí, el borrado falla y se
            // devuelve Failure (igual que en Firebase). El ViewModel ignora
            // el resultado de este borrado, así que no bloquea nada.
            Resource.Failure(e)
        }
    }

    /**
     * Ruta del objeto en el bucket para la imagen de un producto.
     * - Reemplazo (nameImgToReplace viene de la URL actual del producto):
     *   si la URL ya es de Supabase, se extrae la ruta después de
     *   "/object/public/<bucket>/"; si es una URL legacy de Firebase, se usa
     *   el nombre del archivo dentro de la carpeta del usuario.
     * - Imagen nueva: "<uid>/<millis>.jpg" (mismo criterio que en Firebase).
     */
    private fun resolveImagePath(nameImgToReplace: String?, userId: String): String {
        val raw = nameImgToReplace?.replace("%20", " ")?.trim().orEmpty()
        val fromSupabaseUrl = raw
            .substringAfter("/object/public/$BUCKET_PRODUCTS/", "")
            .substringBefore("?")
            .trim()
        val fileName = raw.substringAfterLast("/").substringBefore("?").trim()
        return when {
            fromSupabaseUrl.isNotBlank() -> fromSupabaseUrl
            fileName.isNotBlank() -> "$userId/$fileName"
            else -> "$userId/${System.currentTimeMillis()}.jpg"
        }
    }

 /*   override suspend fun getProductsById(productId: String?): Resource<Product> {
        var product: Product? = null
        return try {
            getProductsReference().orderByChild("productId").equalTo(productId).get()
                .await().children.map {
                    product = it.getValue(Product::class.java)
                }
            Resource.Success(product!!)
        } catch (exception: Exception) {
            Resource.Failure(exception)
        }
    }

    override suspend fun getProductsByName(productName: String?): Resource<List<Product>> {
        return try {
            val productList = mutableListOf<Product>()
            getProductsReference().orderByChild("productName")
                .startAt((productName ?: "").lowercase())
                .endAt((productName ?: "").lowercase() + "\uf8ff").get()
                .await().children.forEach { snapShot ->
                    val product = snapShot.getValue(Product::class.java)
                    product?.let {
                        productList.add(it)
                    }
                }
            Resource.Success(productList)
        } catch (exception: Exception) {
            Resource.Success(emptyList())
        }
    }

    override suspend fun uploadProductImage(
        imageFile: File,
        nameImgToReplace: String?
    ): Resource<Uri> {
        return try {
            val uploadTask =
                getStorageReference(nameImgToReplace)?.putFile(imageFile.toUri())?.await()
            val downloadUrlImg = uploadTask?.storage?.downloadUrl?.await()
            imageFile.delete()
            Resource.Success(downloadUrlImg.toString().toUri())
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Failure(e)
        }
    }

    override suspend fun updateProduct(product: Product): Resource<Any> {
        return try {
            getProductsReference().child(product.productId).setValue(product)
            Resource.Success(Any())
        } catch (exception: Exception) {
            Resource.Failure(exception)
        }
    }

    override suspend fun updateStockProduct(
        productId: String,
        newStock: Int
    ): Resource<Any> {
        return try {
            getProductsReference().child(productId).child("inStock").setValue(newStock)
            Resource.Success(Any())
        } catch (exception: Exception) {
            Resource.Failure(exception)
        }
    }

    override suspend fun createProduct(product: Product): Resource<Any> {
        return try {
            getProductsReference().child(product.productId).setValue(product)
            Resource.Success(Any())
        } catch (exception: Exception) {
            Resource.Failure(exception)
        }
    }

    override suspend fun deleteProduct(productId: String): Resource<Any> {
        return try {
            getProductsReference().child(productId).removeValue()
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun deleteImgProduct(imgName: String?): Resource<Any> {
        return try {
            getStorageReference(imgName)?.delete()
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }

    }


    override fun getProductsReference(): DatabaseReference =
        firebaseDatabase.getReference(Constants.DATABASE_FIREBASE_NAME)
            .child(firebaseAuth.uid ?: "")
            .child(Constants.CLIENT_PRODUCTS_TABLE_FIREBASE)

    override fun getStorageReference(nameImgToReplace: String?): StorageReference? {
        val nameImgFile =
            if (nameImgToReplace.isNullOrEmpty()) "${System.currentTimeMillis()}.jpg" else nameImgToReplace
        return firebaseAuth.uid?.let { userId ->
            firebaseStorage.getReference().child(Constants.DATABASE_FIREBASE_NAME)
                .child(userId)
                .child(Constants.CLIENT_IMAGES_TABLE_FIREBASE)
                .child(nameImgFile)
        }
    }*/


}
