package com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.profile.presentation.impl.FakeProfile
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.toMessage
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EditProfileViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class Fixture(val vm: EditProfileViewModel, val closes: List<Unit>)

    private fun TestScope.fixture(fake: FakeProfile, saved: SavedStateHandle = SavedStateHandle()): Fixture {
        val vm = EditProfileViewModel(fake, fake, fake, fake.removeAvatar, saved)
        val closes = mutableListOf<Unit>()
        backgroundScope.launch { vm.state.collect {} }
        backgroundScope.launch { vm.closeEvents.collect { closes += it } }
        runCurrent()
        return Fixture(vm, closes)
    }

    private fun TestScope.type(field: TextFieldState, text: String) {
        field.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun `fields start from the stored profile and nothing is saveable yet`() = runTest {
        val f = fixture(FakeProfile())

        assertEquals("Alice", f.vm.name.text.toString())
        assertEquals("Hi", f.vm.about.text.toString())
        assertFalse(f.vm.state.value.canSave)
    }

    @Test
    fun `only the changed field is saved then the editor closes`() = runTest {
        val fake = FakeProfile()
        val f = fixture(fake)

        type(f.vm.about, "Out until Monday ")
        assertTrue(f.vm.state.value.canSave)
        f.vm.onSave()
        runCurrent()

        assertEquals(listOf("profile(null,Out until Monday)"), fake.calls)
        assertEquals(1, f.closes.size)
    }

    @Test
    fun `a blank name cannot be saved`() = runTest {
        val f = fixture(FakeProfile())
        type(f.vm.name, "  ")
        assertFalse(f.vm.state.value.canSave)
    }

    @Test
    fun `a failed save shows the error and stays open`() = runTest {
        val fake = FakeProfile().apply { saveResult = SaveResult.Failed(ProfileError.NoConnection) }
        val f = fixture(fake)
        type(f.vm.name, "Alice C.")

        f.vm.onSave()
        runCurrent()

        assertEquals(ProfileError.NoConnection.toMessage(), f.vm.state.value.error)
        assertTrue(f.closes.isEmpty())
        assertFalse(f.vm.state.value.isSaving)
    }

    @Test
    fun `a picked photo is uploaded and removing calls remove`() = runTest {
        val fake = FakeProfile()
        val f = fixture(fake)

        f.vm.onAvatarPicked("file://a.jpg")
        runCurrent()
        f.vm.onRemoveAvatar()
        runCurrent()

        assertEquals(listOf("avatar(file://a.jpg)", "removeAvatar"), fake.calls)
        assertFalse(f.vm.state.value.isUploadingAvatar)
        assertNull(f.vm.state.value.error)
    }

    @Test
    fun `typed text is not overwritten by the stored profile after process death`() = runTest {
        val saved = SavedStateHandle()
        val first = fixture(FakeProfile(), saved)
        type(first.vm.name, "Alice C.")

        val restored = SavedStateHandle.createHandle(saved.savedStateProvider().saveState(), null)
        val second = fixture(FakeProfile(), restored)

        assertEquals("Alice C.", second.vm.name.text.toString())
        assertTrue(second.vm.state.value.canSave)
    }
}
