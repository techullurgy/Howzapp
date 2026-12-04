package com.techullurgy.howzapp.feature.chats.presentation.impl.addmembers

import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeContacts
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeConversation
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeManageMembers
import com.techullurgy.howzapp.feature.chats.presentation.impl.testGroup
import com.techullurgy.howzapp.feature.chats.presentation.impl.testUser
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddGroupMembersViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val contacts = FakeContacts(testUser("alice"), testUser("bob"), testUser("carol"))

    @Test
    fun `members are shown but can't be picked, the picked ones are added and the screen closes`() = runTest {
        val manage = FakeManageMembers()
        val vm = AddGroupMembersViewModel(contacts, FakeConversation(testGroup(members = arrayOf("me", "alice"))), manage, SavedStateHandle(), "g1")
        backgroundScope.launch { vm.state.collect {} }
        val closed = mutableListOf<Unit>()
        backgroundScope.launch { vm.closeEvents.collect { closed += it } }
        settle()

        val alice = vm.state.value.picker.contacts.first { it.userId == "alice" }
        assertTrue(alice.isAlreadyMember)
        vm.onToggle("alice")
        settle()
        assertFalse(vm.state.value.canAdd, "a member can't be picked")

        vm.onToggle("carol")
        vm.onToggle("bob")
        settle()
        assertTrue(vm.state.value.canAdd)
        vm.onAdd()
        settle()

        assertEquals(listOf("add carol, bob"), manage.calls)
        assertEquals(1, closed.size)
    }

    @Test
    fun `a failed add stays open with the reason`() = runTest {
        val manage = FakeManageMembers(GroupResult.Failed(GroupError.GroupFull))
        val vm = AddGroupMembersViewModel(contacts, FakeConversation(testGroup(members = arrayOf("me"))), manage, SavedStateHandle(), "g1")
        backgroundScope.launch { vm.state.collect {} }
        settle()

        vm.onToggle("bob")
        settle()
        vm.onAdd()
        settle()

        assertEquals("The group is full.", vm.state.value.error)
        assertFalse(vm.state.value.isAdding)
    }
}
