package com.techullurgy.howzapp.feature.profile.presentation.impl.settings

import com.techullurgy.howzapp.feature.profile.presentation.impl.FakeProfile
import com.techullurgy.howzapp.feature.profile.presentation.impl.owner
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(fake: FakeProfile): SettingsViewModel {
        val vm = SettingsViewModel(fake, fake.signOut)
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        return vm
    }

    @Test
    fun `shows the owner and is loading until it is stored`() = runTest {
        val fake = FakeProfile(initialOwner = null)
        val vm = viewModel(fake)
        assertTrue(vm.state.value.isLoading)

        fake.ownerFlow.value = owner(avatarUrl = "https://cdn/a.jpg")
        runCurrent()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("Alice", state.name)
        assertEquals("Hi", state.about)
        assertEquals("+919876543210", state.phone)
        assertEquals("https://cdn/a.jpg", state.avatarUrl)
    }

    @Test
    fun `sign out asks first and can be cancelled`() = runTest {
        val fake = FakeProfile()
        val vm = viewModel(fake)

        vm.onSignOutClick()
        runCurrent()
        assertTrue(vm.state.value.confirmSignOut)

        vm.onDismissSignOut()
        runCurrent()
        assertFalse(vm.state.value.confirmSignOut)
        assertTrue(fake.calls.isEmpty())
    }

    @Test
    fun `confirming signs out once`() = runTest {
        val fake = FakeProfile().apply { gate = CompletableDeferred() }
        val vm = viewModel(fake)

        vm.onSignOutClick()
        vm.onConfirmSignOut()
        vm.onConfirmSignOut()
        runCurrent()
        assertTrue(vm.state.value.isSigningOut)
        assertFalse(vm.state.value.confirmSignOut)

        fake.gate!!.complete(Unit)
        runCurrent()
        assertEquals(listOf("signOut"), fake.calls)
        assertFalse(vm.state.value.isSigningOut)
    }
}
