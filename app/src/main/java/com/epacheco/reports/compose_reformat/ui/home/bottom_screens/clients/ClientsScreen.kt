package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.clients

import android.Manifest
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.general_components.CheckPermission
import com.epacheco.reports.compose_reformat.general_components.dialogs.ReportsDialog
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import com.epacheco.reports.compose_reformat.utils.extensions.gotoApplicationContact
import com.epacheco.reports.compose_reformat.model.clients.Client
import com.epacheco.reports.compose_reformat.utils.Constants
import java.text.Normalizer
@Composable
fun ClientsScreen(
    clientsViewModel: ClientsViewModel = hiltViewModel<ClientsViewModel>(),
    onNavigateToClientDetail: (String?) -> Unit,
    onNavigateToCreateClient: (String?) -> Unit,
    onNavigateToProfile: (() -> Unit)? = null,
    isSelectableClient: Boolean = false,
    onClientSelected: ((String) -> Unit)? = null
) {
    val uiState by clientsViewModel.uiState.collectAsState()
    var showPhoneDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        clientsViewModel.handleIntent(ClientUiIntent.LoadClients())
    }

    uiState.errorMessage?.let { msgError ->
        ReportsDialog(
            imgDialog = R.drawable.ic_error,
            confirmButtonText = stringResource(R.string.btn_ok),
            dialogSubTitle = msgError,
            onConfirmation = {
                clientsViewModel.handleIntent(ClientUiIntent.Error())
            })
    }
    // El genérico solo aparece si no hay búsqueda o si coincide con ella.
    val genericMatchesSearch = uiState.clientName.isBlank() ||
            Constants.ID_GENERIC_SALES.normalizedForSearch()
                .contains(uiState.clientName.normalizedForSearch())
    val listToShow = if (!isSelectableClient && genericMatchesSearch) {
        listOf(
            Client(
                id = Constants.ID_GENERIC_SALES,
                name = Constants.ID_GENERIC_SALES
            )
        ) + uiState.listClients
    } else {
        uiState.listClients
    }

    ClientsView(
        listToShow,
        onNavigateToProfile = { onNavigateToProfile?.invoke() },
        onClientSelected = { client ->
            if (isSelectableClient) {
                onClientSelected?.invoke(client.id)
            } else {
                onNavigateToClientDetail.invoke(client.id)
            }

        },
        onNavigateToCreateClient = { idClient ->
            onNavigateToCreateClient.invoke(idClient)
        },
        isRefreshing = uiState.isLoading,
        onRefresh = {
            clientsViewModel.handleIntent(ClientUiIntent.LoadClients())
        },
        inputName = uiState.clientName,
        onInputNameChanged = {
            clientsViewModel.onInputNameChanged(it)
        },
        onPhoneClick = {
            clientsViewModel.onPhoneClientChanged(it)
            showPhoneDialog = true
            Log.e("phoneClick", "ClientsScreen: ${it}")
        },
        genericTotalSold = uiState.genericTotalSold,
        onDeleteClient = { client ->
            clientsViewModel.handleIntent(ClientUiIntent.DeleteClient(client.id))
        }
    )

    if (showPhoneDialog) {
        CheckPermission(
            permission = Manifest.permission.CALL_PHONE,
            iconPermission = R.drawable.ic_vector_phone,
            onGranted = {
                context.gotoApplicationContact(uiState.clientPhone)
                showPhoneDialog = false
            },
            permissionRationaleTitle = stringResource(R.string.permission_phone_title),
            permissionOpenSettingsTitle = stringResource(R.string.permission_phone_settings_title),
            onCancel = { showPhoneDialog = false }
        )

    }
}

@Preview
@Composable
fun ClientsScreenPreview() {
    ReportsGoTheme {
        ClientsView()
    }
}
/** Minúsculas y sin acentos, para buscar como en iOS. */
private fun String.normalizedForSearch(): String =
    Normalizer.normalize(lowercase().trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
