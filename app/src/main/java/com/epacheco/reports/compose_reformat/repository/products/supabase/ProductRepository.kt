package com.epacheco.reports.compose_reformat.repository.products.supabase


import com.epacheco.reports.compose_reformat.model.products.supabase.ProductDto

import android.net.Uri
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.products.Product
import java.io.File

interface ProductRepository {
    /*suspend fun createProduct(product: Product): Boolean
    suspend fun getProducts(): List<ProductDto>?
    suspend fun getProduct(id: String): ProductDto
    suspend fun deleteProduct(id: String)
    suspend fun updateProduct(
        id: String, name: String, price: Double, imageName: String, imageFile: ByteArray
    )*/

    suspend fun getProductsById(productId: String?): Resource<Product>
    suspend fun getProductsByName(productName: String?): Resource<List<Product>>
    suspend fun uploadProductImage(imageFile: File, nameImgToReplace: String? = null): Resource<Uri>
    suspend fun updateProduct(product: Product): Resource<Any>
    suspend fun updateStockProduct(productId: String, newStock: Int): Resource<Any>
    suspend fun createProduct(product: Product): Resource<Any>
    suspend fun deleteProduct(productId: String): Resource<Any>
    suspend fun deleteImgProduct(imgName: String?): Resource<Any>

}