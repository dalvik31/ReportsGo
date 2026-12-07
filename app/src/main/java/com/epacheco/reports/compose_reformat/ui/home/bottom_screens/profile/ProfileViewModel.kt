package com.epacheco.reports.compose_reformat.ui.home.bottom_screens.profile

import android.app.Activity
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.ReportsApp
import com.epacheco.reports.compose_reformat.domain.user.SendEmailVerificationUseCase
import com.epacheco.reports.compose_reformat.domain.user.UpdateProfileUseCase
import com.epacheco.reports.compose_reformat.domain.user.UploadImgProfileUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.CurrentUserUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.CurrentUserUseCase.Input
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignOutUseCase
import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.repository.donation.DonationRepository
import com.epacheco.reports.compose_reformat.ui.base.BaseViewModel
import com.epacheco.reports.compose_reformat.utils.extensions.compress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val signOutUseCase: SignOutUseCase,
    private val currentUserUseCase: CurrentUserUseCase,
    private val uploadImgProfileUseCase: UploadImgProfileUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val sendEmailVerificationUseCase: SendEmailVerificationUseCase,
    private val donationRepository: DonationRepository,
    private val app: ReportsApp
) :
    BaseViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    private val _effectFlow = MutableSharedFlow<ProfileUiEffect>()
    val effectFlow: SharedFlow<ProfileUiEffect> = _effectFlow

    init {
        getProfile()
    }

    fun handleIntent(intent: ProfileUiIntent) {
        when (intent) {
            ProfileUiIntent.Logout -> doLogout()
            ProfileUiIntent.Error -> setErrorMsg()
            is ProfileUiIntent.UploadProfileImage -> uploadProfileImage(intent.imageFile)
            ProfileUiIntent.SendEmailVerification -> sendEmailVerification()
            ProfileUiIntent.LoadDonations -> loadDonations()
        }
    }

    private fun getProfile() = viewModelScope.launch {
        loading(true)
        when (val result = currentUserUseCase.execute(Input())) {
            is CurrentUserUseCase.Output.Failure -> {
                _uiState.update { it.copy(errorMessage = result.exception.message) }
            }

            is CurrentUserUseCase.Output.Success -> {
                _uiState.update {
                    it.copy(
                        userProfile = result.userInfo,
                    )
                }
            }
        }
        loading(false)
    }

    private fun loadDonations() {
        viewModelScope.launch {
            loading(true)
            // Por si una compra anterior quedó sin consumir.
            donationRepository.consumePendingPurchases()
            donationRepository.loadProducts()
                .onSuccess { products ->
                    _uiState.update { it.copy(donationProducts = products) }
                }
                .onFailure { exception ->
                    setErrorMsg(exception.message)
                }
            loading(false)
        }
    }

    fun launchDonation(activity: Activity, product: ProductDetails) {
        val result = donationRepository.launchDonation(activity, product)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            setErrorMsg(result.debugMessage)
        }
    }


    private fun updateProfile(url: Uri) {
        viewModelScope.launch {
            loading(true)
            when (val updateImgProfileResponse = updateProfileUseCase(url)) {
                is Resource.Failure ->
                    setErrorMsg(updateImgProfileResponse.exception.message)

                is Resource.Success -> {
                    getProfile()
                }
            }
            loading(false)
        }
    }

    private fun doLogout() {
        viewModelScope.launch {
            loading(true)
            when (val result = signOutUseCase.execute(SignOutUseCase.Input())) {
                is SignOutUseCase.Output.Success -> {
                    _effectFlow.emit(ProfileUiEffect.NavigateToLogin)
                }

                is SignOutUseCase.Output.Failure -> {
                    setErrorMsg(result.exception.message)
                }
            }
            loading(false)
        }
    }

    private fun sendEmailVerification() {
        viewModelScope.launch {
            when (val sendEmailVerificationResponse = sendEmailVerificationUseCase()) {
                is Resource.Failure -> {
                    setErrorMsg(sendEmailVerificationResponse.exception.message)
                }

                is Resource.Success -> {
                    _uiState.update { it.copy(successMsg = app.getString(R.string.lbl_send_email_to_verified_success)) }
                }
            }
        }
    }


    private fun uploadProfileImage(imageFile: File?) {
        viewModelScope.launch {
            imageFile?.let {
                loading(true)
                when (val uploadImageResponse =
                    uploadImgProfileUseCase(imageFile.compress(app))) {
                    is Resource.Failure ->
                        setErrorMsg(uploadImageResponse.exception.message)

                    is Resource.Success -> {
                        // La subida ya guarda la URL en avatar_url; solo
                        // falta recargar el perfil para ver la foto nueva.
                        getProfile()
                    }
                }
                loading(false)
            }
        }
    }

    override fun setErrorMsg(msgError: String?) {
        _uiState.update { it.copy(errorMessage = msgError, successMsg = null) }
    }


    override fun loading(showLoading: Boolean) {
        _uiState.update { it.copy(isLoading = showLoading) }
    }
}