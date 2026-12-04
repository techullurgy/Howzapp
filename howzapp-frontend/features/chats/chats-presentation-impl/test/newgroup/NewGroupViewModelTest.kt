package com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.chats.domain.api.models.CreateGroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeContacts
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeCreateGroup
import com.techullurgy.howzapp.feature.chats.presentation.impl.testUser
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import com.techullurgy.howzapp.feature.chats.presentation.impl.settle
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
class NewGroupViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val contacts = FakeContacts(testUser("alice"), testUser("bob"), testUser("carol"))

    private fun viewModel(create: FakeCreateGroup = FakeCreateGroup(), handle: SavedStateHandle = SavedStateHandle()) =
        NewGroupViewModel(contacts, create, handle)

    @Test
    fun `contacts load, search filters the list but keeps the picked ones`() = runTest {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        settle()
        assertEquals(listOf("alice", "bob", "carol"), vm.state.value.picker.contacts.map { it.userId })
        assertFalse(vm.state.value.canContinue)

        vm.onToggle("alice")
        vm.search.setTextAndPlaceCursorAtEnd("bo")
        settle()

        assertEquals(listOf("bob"), vm.state.value.picker.contacts.map { it.userId })
        assertEquals(listOf("alice"), vm.state.value.picker.selected.map { it.userId })
        assertTrue(vm.state.value.canContinue)
    }

    @Test
    fun `next needs a member, create needs a name, and back returns to the members`() = runTest {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        settle()

        vm.onNext()
        assertEquals(NewGroupStep.Members, vm.state.value.step)
        vm.onToggle("bob")
        vm.onNext()
        settle()
        assertEquals(NewGroupStep.Details, vm.state.value.step)
        assertFalse(vm.state.value.canCreate)

        vm.title.setTextAndPlaceCursorAtEnd("   ")
        settle()
        assertFalse(vm.state.value.canCreate)
        vm.title.setTextAndPlaceCursorAtEnd("x".repeat(101))
        settle()
        assertFalse(vm.state.value.canCreate)
        vm.title.setTextAndPlaceCursorAtEnd("Trip")
        settle()
        assertTrue(vm.state.value.canCreate)

        assertTrue(vm.onBack())
        settle()
        assertEquals(NewGroupStep.Members, vm.state.value.step)
        assertFalse(vm.onBack(), "back on the first step closes the screen")
    }

    @Test
    fun `creating sends the picks and emits the new group`() = runTest {
        val create = FakeCreateGroup()
        val vm = viewModel(create)
        backgroundScope.launch { vm.state.collect {} }
        val created = mutableListOf<String>()
        backgroundScope.launch { vm.createdEvents.collect { created += it } }
        settle()

        vm.onToggle("alice")
        vm.onToggle("carol")
        vm.onNext()
        vm.title.setTextAndPlaceCursorAtEnd("Trip")
        vm.onIconPicked("file://icon.jpg")
        settle()
        vm.onCreate()
        settle()

        assertEquals<List<Triple<String, List<UserId>, String?>>>(listOf(Triple("Trip", listOf(UserId("alice"), UserId("carol")), "file://icon.jpg")), create.calls)
        assertEquals(listOf("g-new"), created)
    }

    @Test
    fun `a failed create shows why and keeps everything`() = runTest {
        val vm = viewModel(FakeCreateGroup(CreateGroupResult.Failed(GroupError.NoConnection)))
        backgroundScope.launch { vm.state.collect {} }
        settle()
        vm.onToggle("alice")
        vm.onNext()
        vm.title.setTextAndPlaceCursorAtEnd("Trip")
        settle()

        vm.onCreate()
        settle()

        assertEquals("No connection. Nothing was changed.", vm.state.value.error)
        assertEquals(NewGroupStep.Details, vm.state.value.step)
        assertTrue(vm.state.value.canCreate)
    }

    @Test
    fun `picks, step and photo survive a new view model on the same saved state`() = runTest {
        val handle = SavedStateHandle()
        val first = viewModel(handle = handle)
        val firstJob = backgroundScope.launch { first.state.collect {} }
        settle()
        first.onToggle("bob")
        settle()
        first.onNext()
        first.onIconPicked("file://icon.jpg")
        firstJob.cancel()

        val second = viewModel(handle = handle)
        backgroundScope.launch { second.state.collect {} }
        settle()

        assertEquals(NewGroupStep.Details, second.state.value.step)
        assertEquals(listOf("bob"), second.state.value.picker.selected.map { it.userId })
        assertEquals("file://icon.jpg", second.state.value.iconFile)
        assertNull(second.state.value.error)
    }
}
