package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.clients

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.viewModelScope
import com.epacheco.reports.compose_reformat.domain.clients.DeleteClientUseCase
import com.epacheco.reports.compose_reformat.domain.clients.GetClientByNameUseCase
import com.epacheco.reports.compose_reformat.model.clients.Client
import java.text.Normalizer
import com.epacheco.reports.compose_reformat.domain.finances.GetFinancesByClientIdUseCase
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.Finances.PaymentType
import com.epacheco.reports.compose_reformat.ui.base.BaseViewModel
import com.epacheco.reports.compose_reformat.utils.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ClientsViewModel @Inject constructor(
    private val getClientByNameUseCase: GetClientByNameUseCase,
    private val getFinancesByClientIdUseCase: GetFinancesByClientIdUseCase,
    private val deleteClientUseCase: DeleteClientUseCase
) :
    BaseViewModel() {
    private var handler: Handler? = null
    private var allClients: List<Client> = emptyList()

    private val _uiState = MutableStateFlow(ClientsUiState())
    val uiState: StateFlow<ClientsUiState> = _uiState


    fun handleIntent(intent: ClientUiIntent) {
        when (intent) {
            is ClientUiIntent.Error -> setErrorMsg(intent.msgError)
            is ClientUiIntent.LoadClients -> downloadClients()
            is ClientUiIntent.DeleteClient -> deleteClient(intent.clientId)
        }
    }


    private fun downloadClients() {
        // La búsqueda es local (nombre completo, sin mayúsculas ni
        // acentos); del servidor siempre se trae la lista completa.
        getClientsByName(null)
    }

    fun getClientsByName(clientNameToSearch: String? = null) = viewModelScope.launch {
        loading(true)
        when (val clientsResponse = getClientByNameUseCase(clientNameToSearch)) {
            is Resource.Failure -> {
                setErrorMsg(clientsResponse.exception.message)
            }

            is Resource.Success -> {
                if (clientNameToSearch == null) {
                    loadGenericTotalSold()
                }
                allClients = clientsResponse.result
                _uiState.update {
                    it.copy(
                        listClients = filterClients(allClients, it.clientName)
                    )
                }
            }
        }
        loading(false)
    }

    private fun loadGenericTotalSold() = viewModelScope.launch {
        when (val response = getFinancesByClientIdUseCase(Constants.ID_GENERIC_SALES)) {
            is Resource.Success -> {
                val total = response.result
                    .filter { it.paymentType != PaymentType.PAY }
                    .sumOf { it.productPriceSale * it.auxStock }
                _uiState.update { it.copy(genericTotalSold = total) }
            }

            is Resource.Failure -> {
                // Sin total: se queda en 0.0, no bloquea la lista.
            }
        }
    }

    fun onInputNameChanged(inputName: String) {
        _uiState.update {
            it.copy(
                clientName = inputName,
                listClients = filterClients(allClients, inputName)
            )
        }
    }

    private fun filterClients(clients: List<Client>, query: String): List<Client> {
        val normalizedQuery = query.normalizedForSearch()
        if (normalizedQuery.isBlank()) return clients
        return clients.filter { client ->
            "${client.name} ${client.lastNanme}".normalizedForSearch()
                .contains(normalizedQuery)
        }
    }

    private fun deleteClient(clientId: String) = viewModelScope.launch {
        loading(true)
        when (val response = deleteClientUseCase(clientId)) {
            is Resource.Success -> downloadClients()
            is Resource.Failure -> setErrorMsg(response.exception.message)
        }
        loading(false)
    }

    fun onPhoneClientChanged(inputPhone: String) {
        _uiState.update {
            it.copy(clientPhone = inputPhone)
        }
    }


    fun getHandler(): Handler? {
        if (handler == null) {
            handler = Handler(Looper.getMainLooper())
        }
        return handler
    }

    override fun setErrorMsg(msgError: String?) {
        _uiState.update { it.copy(errorMessage = msgError) }
    }

    override fun loading(showLoading: Boolean) {
        _uiState.update { it.copy(isLoading = showLoading) }
    }
}
/** Minúsculas y sin acentos, para buscar como en iOS. */
private fun String.normalizedForSearch(): String =
    Normalizer.normalize(lowercase().trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
