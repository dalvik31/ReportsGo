package com.epacheco.reports.compose_reformat.domain.sales

import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.repository.sales.SalesRepository
import javax.inject.Inject

class CreateAbonoUseCase @Inject constructor(private val salesRepository: SalesRepository) {
    suspend operator fun invoke(
        clientId: String,
        amount: Double,
        concept: String
    ): Resource<Any> {
        return salesRepository.createAbono(clientId, amount, concept)
    }
}
