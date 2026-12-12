package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.models.SignInError
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.RequestSignInCodeUseCase
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.VerifySignInCodeUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeAuth(
        var requestResult: RequestCodeResult = RequestCodeResult.CodeSent(30),
        var verifyResult: VerifyCodeResult = VerifyCodeResult.SignedIn(isNewUser = false),
    ) : RequestSignInCodeUseCase, VerifySignInCodeUseCase {
        val requested = mutableListOf<PhoneNumber>()
        val verified = mutableListOf<Pair<PhoneNumber, String>>()
        override suspend fun invoke(phone: PhoneNumber): RequestCodeResult = requestResult.also { requested += phone }
        override suspend fun invoke(phone: PhoneNumber, code: String): VerifyCodeResult =
            verifyResult.also { verified += phone to code }
    }

    private fun TestScope.viewModel(auth: FakeAuth = FakeAuth(), saved: SavedStateHandle = SavedStateHandle()): SignInViewModel {
        val vm = SignInViewModel(auth, auth, saved)
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.type(vararg edits: Pair<androidx.compose.foundation.text.input.TextFieldState, String>) {
        edits.forEach { (field, text) -> field.setTextAndPlaceCursorAtEnd(text) }
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    private fun TestScope.enterPhone(vm: SignInViewModel) = type(vm.countryCode to "+91", vm.number to "98765 43210")

    @Test
    fun `next is enabled only for a valid number`() = runTest {
        val vm = viewModel()
        assertFalse(vm.state.value.canSubmitPhone)

        type(vm.countryCode to "+91", vm.number to "123")
        assertFalse(vm.state.value.canSubmitPhone)

        enterPhone(vm)
        assertTrue(vm.state.value.canSubmitPhone)
    }

    @Test
    fun `submitting an invalid number shows an error without a server call`() = runTest {
        val auth = FakeAuth()
        val vm = viewModel(auth)
        type(vm.countryCode to "+91", vm.number to "12")

        vm.onSubmitPhone()
        runCurrent()

        assertEquals(SignInError.InvalidPhoneNumber.toMessage(), vm.state.value.error)
        assertTrue(auth.requested.isEmpty())
    }

    @Test
    fun `a sent code moves to the code step with the resend countdown`() = runTest {
        val auth = FakeAuth(requestResult = RequestCodeResult.CodeSent(resendAfterSeconds = 3))
        val vm = viewModel(auth)
        enterPhone(vm)

        vm.onSubmitPhone()
        runCurrent()

        assertEquals(listOf(PhoneNumber.parse("+91", "9876543210")!!), auth.requested)
        val state = vm.state.value
        assertEquals(SignInStep.CODE, state.step)
        assertEquals("+919876543210", state.phone)
        assertEquals(3, state.resendInSeconds)

        advanceTimeBy(3_001)
        assertEquals(0, vm.state.value.resendInSeconds)
    }

    @Test
    fun `a failed code request stays on the phone step with the error`() = runTest {
        val vm = viewModel(FakeAuth(requestResult = RequestCodeResult.Failed(SignInError.NoConnection)))
        enterPhone(vm)

        vm.onSubmitPhone()
        runCurrent()

        assertEquals(SignInStep.PHONE, vm.state.value.step)
        assertEquals(SignInError.NoConnection.toMessage(), vm.state.value.error)
        assertFalse(vm.state.value.isBusy)
    }

    @Test
    fun `verify is enabled for six digits and sends the code`() = runTest {
        val auth = FakeAuth()
        val vm = viewModel(auth)
        enterPhone(vm)
        vm.onSubmitPhone()
        runCurrent()

        type(vm.code to "12345")
        assertFalse(vm.state.value.canSubmitCode)
        type(vm.code to "123456")
        assertTrue(vm.state.value.canSubmitCode)

        vm.onSubmitCode()
        runCurrent()

        assertEquals("123456", auth.verified.single().second)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `a wrong code shows the error and keeps the code while an expired one clears it`() = runTest {
        val auth = FakeAuth(verifyResult = VerifyCodeResult.Failed(SignInError.WrongCode))
        val vm = viewModel(auth)
        enterPhone(vm)
        vm.onSubmitPhone()
        runCurrent()
        type(vm.code to "111111")

        vm.onSubmitCode()
        runCurrent()
        assertEquals(SignInError.WrongCode.toMessage(), vm.state.value.error)
        assertEquals("111111", vm.code.text.toString())

        auth.verifyResult = VerifyCodeResult.Failed(SignInError.CodeExpired)
        vm.onSubmitCode()
        runCurrent()
        assertEquals(SignInError.CodeExpired.toMessage(), vm.state.value.error)
        assertEquals("", vm.code.text.toString())
    }

    @Test
    fun `resend waits for the countdown`() = runTest {
        val auth = FakeAuth(requestResult = RequestCodeResult.CodeSent(resendAfterSeconds = 5))
        val vm = viewModel(auth)
        enterPhone(vm)
        vm.onSubmitPhone()
        runCurrent()

        vm.onResendCode()
        runCurrent()
        assertEquals(1, auth.requested.size)

        advanceTimeBy(5_001)
        vm.onResendCode()
        runCurrent()
        assertEquals(2, auth.requested.size)
    }

    @Test
    fun `changing the number goes back to the phone step and clears the code`() = runTest {
        val vm = viewModel()
        enterPhone(vm)
        vm.onSubmitPhone()
        runCurrent()
        type(vm.code to "123")

        vm.onChangeNumber()
        runCurrent()

        assertEquals(SignInStep.PHONE, vm.state.value.step)
        assertEquals("", vm.code.text.toString())
        assertEquals("98765 43210", vm.number.text.toString())
    }

    @Test
    fun `the step and typed text survive process death`() = runTest {
        val saved = SavedStateHandle()
        val first = viewModel(saved = saved)
        enterPhone(first)
        first.onSubmitPhone()
        runCurrent()
        type(first.code to "12")

        // Process death: only what the handle saves comes back.
        val restored = SavedStateHandle.createHandle(saved.savedStateProvider().saveState(), null)
        val second = viewModel(saved = restored)

        assertEquals(SignInStep.CODE, second.state.value.step)
        assertEquals("+919876543210", second.state.value.phone)
        assertEquals("12", second.code.text.toString())
    }
}
