package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.products

import androidx.lifecycle.viewModelScope
import com.epacheco.reports.compose_reformat.domain.products.GetProductsByNameUseCase
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.products.Product
import com.epacheco.reports.compose_reformat.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer
import javax.inject.Inject

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val productsByNameUseCase: GetProductsByNameUseCase
) :
    BaseViewModel() {

    private var allProducts: List<Product> =
        emptyList()

    private val _inputProductName = MutableStateFlow("")
    val inputProductName: StateFlow<String> = _inputProductName

    private val _uiState = MutableStateFlow(ProductsUiState())
    val uiState: StateFlow<ProductsUiState> = _uiState


    fun handleIntent(intent: ProductsUiIntent) {
        when (intent) {
            ProductsUiIntent.LoadProducts -> downloadProducts()
            is ProductsUiIntent.Error -> setErrorMsg(intent.msgError)
        }
    }

    private fun downloadProducts() {
        // Siempre se trae la lista completa; el filtro es local.
        getProductsByName(null)
    }

    fun getProductsByName(productNameToSearch: String? = null) = viewModelScope.launch {
        loading(true)
        when (val productsResponse = productsByNameUseCase(null)) {
            is Resource.Failure -> {
                setErrorMsg(productsResponse.exception.message)
            }

            is Resource.Success -> {
                allProducts = productsResponse.result
                applyFilter(productNameToSearch ?: _inputProductName.value)
            }
        }
        loading(false)
    }

    private fun applyFilter(query: String) {
        val normalizedQuery = query.normalizedForSearch()
        _uiState.update {
            it.copy(
                listProducts = if (normalizedQuery.isEmpty()) {
                    allProducts
                } else {
                    allProducts.filter { product ->
                        product.productName.normalizedForSearch()
                            .contains(normalizedQuery)
                    }
                }
            )
        }
    }

    private fun String.normalizedForSearch(): String =
        Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")

    fun onInputNameChanged(inputName: String) {
        _inputProductName.value = inputName
        if (allProducts.isEmpty()) {
            downloadProducts()
        } else {
            applyFilter(inputName)
        }
    }

    override fun setErrorMsg(msgError: String?) {
        _uiState.update { it.copy(errorMessage = msgError) }
    }


    override fun loading(showLoading: Boolean) {
        _uiState.update { it.copy(isLoading = showLoading) }
    }


}