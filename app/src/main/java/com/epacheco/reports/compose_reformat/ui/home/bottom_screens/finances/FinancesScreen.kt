package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.finances

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import com.epacheco.reports.compose_reformat.utils.DateUtils


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancesScreen(
    financesViewModel: FinancesViewModel = hiltViewModel<FinancesViewModel>(),
    initialDate: String? = System.currentTimeMillis().toString(),
    finalDate: String? = System.currentTimeMillis().toString(),
    onSelectDateScreen: (() -> Unit)? = null,
    onBackPressed: (() -> Unit)? = null,
) {

    val uiState by financesViewModel.uiState.collectAsState()


    LaunchedEffect(initialDate, finalDate) {
        if (!initialDate.isNullOrEmpty() && !finalDate.isNullOrEmpty()) {
            financesViewModel.handleIntent(FinancesUiIntent.SetInitialDate(initialDate))
            financesViewModel.handleIntent(FinancesUiIntent.SetFinalDate(finalDate))

        }
        financesViewModel.handleIntent(FinancesUiIntent.LoadFinancesItems)
    }

    val displayFinalDateMillis =
        finalDate?.toLongOrNull()?.minus(86_400_000L)
            ?: System.currentTimeMillis()

    FinancesView(
        orderMainMainList = uiState.financesList,
        isRefreshing = uiState.isLoading,
        onRefresh = {
            financesViewModel.handleIntent(FinancesUiIntent.LoadFinancesItems)
        },
        onBackPressed = {
            onBackPressed?.invoke()
        },
        initialDate = DateUtils.dateFormatLocal(
            initialDate.toString().ifEmpty { System.currentTimeMillis().toString() },
            DateUtils.FORMAT_DATE3
        ),
        finalDate = DateUtils.dateFormatLocal(
            finalDate.toString().ifEmpty { System.currentTimeMillis().toString() },
            DateUtils.FORMAT_DATE3
        ),
        onSelectDatePressed = {
            onSelectDateScreen?.invoke()
        },
    )


}

@Preview(showBackground = true, showSystemUi = false)
@Composable
fun FinancesScreenPreview() {
    ReportsGoTheme {
        FinancesView()
    }

}