package com.techullurgy.howzapp.feature.profile.presentation.impl.setup

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.profile.presentation.impl.FakeProfile
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.toMessage
import com.techullurgy.howzapp.feature.profile.presentation.impl.owner
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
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
class ProfileSetupViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(fake: FakeProfile): ProfileSetupViewModel {
        val vm = ProfileSetupViewModel(fake, fake, fake, fake.completeSetup, SavedStateHandle())
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.typeName(vm: ProfileSetupViewModel, text: String) {
        vm.name.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun `next needs a name then saves it and completes the setup`() = runTest {
        val fake = FakeProfile(initialOwner = owner(name = null, about = null))
        val vm = viewModel(fake)
        assertFalse(vm.state.value.canContinue)

        typeName(vm, "Alice")
        assertTrue(vm.state.value.canContinue)
        vm.onContinue()
        runCurrent()

        assertEquals(listOf("profile(Alice,null)", "completeSetup"), fake.calls)
    }

    @Test
    fun `a failed save does not complete the setup`() = runTest {
        val fake = FakeProfile().apply { saveResult = SaveResult.Failed(ProfileError.NoConnection) }
        val vm = viewModel(fake)
        typeName(vm, "Alice")

        vm.onContinue()
        runCurrent()

        assertEquals(listOf("profile(Alice,null)"), fake.calls)
        assertEquals(ProfileError.NoConnection.toMessage(), vm.state.value.error)
    }

    @Test
    fun `a picked photo is uploaded and shown`() = runTest {
        val fake = FakeProfile(initialOwner = owner(name = null))
        val vm = viewModel(fake)

        vm.onAvatarPicked("file://me.jpg")
        runCurrent()
        fake.ownerFlow.value = owner(name = null, avatarUrl = "https://cdn/me.jpg")
        runCurrent()

        assertEquals(listOf("avatar(file://me.jpg)"), fake.calls)
        assertEquals("https://cdn/me.jpg", vm.state.value.avatarUrl)
    }
}
