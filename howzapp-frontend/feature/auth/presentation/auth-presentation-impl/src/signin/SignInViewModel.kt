package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.models.SignInError
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.RequestSignInCodeUseCase
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.VerifySignInCodeUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Signing in: the phone step requests a code, the code step verifies it. A successful verify stores the session
 * (in the domain), and the app shell replaces this screen; the ViewModel has no "signed in" event.
 *
 * The country code, number and code are [TextFieldState]s kept in the [SavedStateHandle], and so is the current step,
 * so a configuration change or process death keeps the user on the code step with what they typed.
 */
@OptIn(SavedStateHandleSaveableApi::class)
@KoinViewModel
internal class SignInViewModel(
    @Provided private val requestSignInCodeUseCase: RequestSignInCodeUseCase,
    @Provided private val verifySignInCodeUseCase: VerifySignInCodeUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val countryCode: TextFieldState =
        savedStateHandle.saveable(key = COUNTRY_CODE_KEY, saver = TextFieldState.Saver) { TextFieldState("+") }
    val number: TextFieldState =
        savedStateHandle.saveable(key = NUMBER_KEY, saver = TextFieldState.Saver) { TextFieldState() }
    val code: TextFieldState =
        savedStateHandle.saveable(key = CODE_KEY, saver = TextFieldState.Saver) { TextFieldState() }

    private val step = savedStateHandle.getStateFlow(STEP_KEY, SignInStep.PHONE.name)

    private data class Progress(val isBusy: Boolean = false, val resendInSeconds: Int = 0, val error: SignInError? = null)

    private val progress = MutableStateFlow(Progress())
    private var countdown: Job? = null

    private val enteredPhone get() = PhoneNumber.parse(countryCode.text.toString(), number.text.toString())

    val state: StateFlow<SignInUiState> = combine(
        step,
        snapshotFlow { enteredPhone },
        snapshotFlow { code.text.trim().length == CODE_LENGTH && code.text.all { it.isDigit() } },
        progress,
    ) { step, phone, codeComplete, progress ->
        val current = SignInStep.valueOf(step)
        SignInUiState(
            step = current,
            phone = phone?.e164?.takeIf { current == SignInStep.CODE },
            canSubmitPhone = phone != null && !progress.isBusy,
            canSubmitCode = codeComplete && !progress.isBusy,
            isBusy = progress.isBusy,
            resendInSeconds = progress.resendInSeconds,
            error = progress.error?.toMessage(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SignInUiState())

    fun onSubmitPhone() {
        if (progress.value.isBusy) return
        val phone = enteredPhone ?: run {
            progress.update { it.copy(error = SignInError.InvalidPhoneNumber) }
            return
        }
        requestCode(phone) {
            code.clearText()
            savedStateHandle[STEP_KEY] = SignInStep.CODE.name
        }
    }

    fun onResendCode() {
        val phone = enteredPhone ?: return
        if (progress.value.isBusy || progress.value.resendInSeconds > 0) return
        requestCode(phone) { code.clearText() }
    }

    fun onSubmitCode() {
        val phone = enteredPhone ?: return
        if (progress.value.isBusy) return
        progress.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            when (val result = verifySignInCodeUseCase(phone, code.text.toString())) {
                is VerifyCodeResult.SignedIn -> progress.update { it.copy(isBusy = false) }
                is VerifyCodeResult.Failed -> {
                    if (result.error == SignInError.CodeExpired) code.clearText()
                    progress.update { it.copy(isBusy = false, error = result.error) }
                }
            }
        }
    }

    /** Back from the code step to edit the number. */
    fun onChangeNumber() {
        countdown?.cancel()
        progress.value = Progress()
        code.clearText()
        savedStateHandle[STEP_KEY] = SignInStep.PHONE.name
    }

    private fun requestCode(phone: PhoneNumber, onSent: () -> Unit) {
        progress.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            when (val result = requestSignInCodeUseCase(phone)) {
                is RequestCodeResult.CodeSent -> {
                    onSent()
                    progress.update { it.copy(isBusy = false) }
                    startCountdown(result.resendAfterSeconds)
                }
                is RequestCodeResult.Failed -> progress.update { it.copy(isBusy = false, error = result.error) }
            }
        }
    }

    private fun startCountdown(seconds: Int) {
        countdown?.cancel()
        progress.update { it.copy(resendInSeconds = seconds.coerceAtLeast(0)) }
        countdown = viewModelScope.launch {
            while (progress.value.resendInSeconds > 0) {
                delay(1_000)
                progress.update { it.copy(resendInSeconds = it.resendInSeconds - 1) }
            }
        }
    }

    companion object {
        const val CODE_LENGTH = 6
        private const val COUNTRY_CODE_KEY = "sign_in_country_code"
        private const val NUMBER_KEY = "sign_in_number"
        private const val CODE_KEY = "sign_in_code"
        private const val STEP_KEY = "sign_in_step"
    }
}
