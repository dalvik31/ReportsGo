package com.epacheco.reports.compose_reformat.model.donation


sealed interface DonationEvent {
    data class Thanks(val productId: String?) : DonationEvent
    data class Failed(val message: String?) : DonationEvent
}