package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.finances

import com.epacheco.reports.compose_reformat.model.sales.Sale
import com.epacheco.reports.compose_reformat.utils.DateUtils


data class FinancesUiState(
    val financesList: List<Sale> = emptyList(),
    val initialDate: String = DateUtils.stringDateToLong(
        DateUtils.dateFormat(
            System.currentTimeMillis().toString(),
            DateUtils.FORMAT_DATE4
        ),
        DateUtils.FORMAT_DATE4
    ).toString(),
    val finalDate: String = DateUtils.stringDateToLong(
        DateUtils.dateFormat(
            System.currentTimeMillis().toString(),
            DateUtils.FORMAT_DATE4,
            1
        ),
        DateUtils.FORMAT_DATE4
    ).toString(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)