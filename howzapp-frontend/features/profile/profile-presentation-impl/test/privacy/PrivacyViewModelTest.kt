package com.techullurgy.howzapp.feature.profile.presentation.impl.privacy

import com.techullurgy.howzapp.feature.profile.presentation.impl.FakeProfile
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.toMessage
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacyViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(fake: FakeProfile): PrivacyViewModel {
        val vm = PrivacyViewModel(fake.observePrivacy, fake.refreshPrivacy, fake)
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        return vm
    }

    @Test
    fun `opening refreshes the settings from the server`() = runTest {
        val fake = FakeProfile()
        viewModel(fake)
        assertEquals(listOf("refreshPrivacy"), fake.calls)
    }

    @Test
    fun `choosing an audience saves it and closes the picker`() = runTest {
        val fake = FakeProfile().apply { gate = CompletableDeferred() }
        val vm = viewModel(fake)

        vm.onEdit(PrivacyPart.LAST_SEEN)
        runCurrent()
        assertEquals(PrivacyPart.LAST_SEEN, vm.state.value.editing)

        vm.onChoose(PrivacyAudience.NOBODY)
        runCurrent()
        assertNull(vm.state.value.editing)
        assertTrue(vm.state.value.isSaving)

        fake.gate!!.complete(Unit)
        runCurrent()
        assertEquals(PrivacySettings(lastSeen = PrivacyAudience.NOBODY), vm.state.value.settings)
        assertEquals(false, vm.state.value.isSaving)
    }

    @Test
    fun `choosing the current audience saves nothing`() = runTest {
        val fake = FakeProfile()
        val vm = viewModel(fake)

        vm.onEdit(PrivacyPart.ABOUT)
        vm.onChoose(PrivacyAudience.EVERYONE)
        runCurrent()

        assertEquals(listOf("refreshPrivacy"), fake.calls)
        assertNull(vm.state.value.editing)
    }

    @Test
    fun `a refused change keeps the stored settings and shows the error`() = runTest {
        val fake = FakeProfile().apply { saveResult = SaveResult.Failed(ProfileError.Rejected) }
        val vm = viewModel(fake)

        vm.onEdit(PrivacyPart.PROFILE_PHOTO)
        vm.onChoose(PrivacyAudience.CONTACTS)
        runCurrent()

        assertEquals(PrivacySettings.DEFAULT, vm.state.value.settings)
        assertEquals(ProfileError.Rejected.toMessage(), vm.state.value.error)
    }
}
