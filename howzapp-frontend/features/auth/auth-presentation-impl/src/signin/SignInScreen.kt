package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** The sign-in screen bound to its [SignInViewModel]. */
@Composable
internal fun SignInScreen(viewModel: SignInViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SignInScreenContent(
        state = state,
        countryCode = viewModel.countryCode,
        number = viewModel.number,
        code = viewModel.code,
        onSubmitPhone = viewModel::onSubmitPhone,
        onSubmitCode = viewModel::onSubmitCode,
        onResendCode = viewModel::onResendCode,
        onChangeNumber = viewModel::onChangeNumber,
    )
}
