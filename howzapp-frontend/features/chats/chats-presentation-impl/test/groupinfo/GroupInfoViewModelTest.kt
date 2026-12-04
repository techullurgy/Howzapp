package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeConversation
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeEditGroup
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeManageMembers
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeObserveUsers
import com.techullurgy.howzapp.feature.chats.presentation.impl.ownerOf
import com.techullurgy.howzapp.feature.chats.presentation.impl.testGroup
import com.techullurgy.howzapp.feature.chats.presentation.impl.testUser
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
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
class GroupInfoViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val me = testUser("me", "Me", UserExistType.OWNER)
    private val users = FakeObserveUsers(me, testUser("alice"), testUser("bob"))

    private class Setup(val vm: GroupInfoViewModel, val group: FakeConversation, val edit: FakeEditGroup, val manage: FakeManageMembers)

    private fun kotlinx.coroutines.test.TestScope.setup(admins: Set<String> = setOf("me")): Setup {
        val group = FakeConversation(testGroup(admins = admins, members = arrayOf("bob", "me", "alice")))
        val edit = FakeEditGroup()
        val manage = FakeManageMembers()
        val vm = GroupInfoViewModel(group, users, ownerOf(me), edit, manage, SavedStateHandle(), "g1")
        backgroundScope.launch { vm.state.collect {} }
        backgroundScope.launch { vm.canRename.collect {} }
        settle()
        return Setup(vm, group, edit, manage)
    }

    @Test
    fun `members are you first, then admins, then by name, with names filled in later`() = runTest {
        val s = setup(admins = setOf("me", "bob"))
        assertEquals(listOf("You", "Bob", "Alice"), s.vm.state.value.members.map { it.name })
        assertTrue(s.vm.state.value.isAdmin)
        assertEquals(3, s.vm.state.value.memberCount)

        users.store(testUser("alice", "Alice Cooper"))
        settle()
        assertEquals("Alice Cooper", s.vm.state.value.members.last().name)
    }

    @Test
    fun `a non-admin can't rename or manage members, only leave`() = runTest {
        val s = setup(admins = setOf("alice"))
        assertFalse(s.vm.state.value.isAdmin)

        s.vm.onRenameClick()
        s.vm.onMemberClick(s.vm.state.value.members.first { it.userId == "bob" })
        assertNull(s.vm.state.value.dialog)

        s.vm.onLeaveClick()
        assertEquals(GroupInfoDialog.ConfirmLeave, s.vm.state.value.dialog)
        s.vm.onLeaveConfirm()
        settle()
        assertEquals(listOf("leave"), s.manage.calls)
        assertNull(s.vm.state.value.dialog)
    }

    @Test
    fun `rename starts from the current name and is only possible once changed`() = runTest {
        val s = setup()
        s.vm.onRenameClick()
        settle()
        assertEquals(GroupInfoDialog.Rename, s.vm.state.value.dialog)
        assertEquals("Trip", s.vm.renameText.text.toString())
        assertFalse(s.vm.canRename.value)

        s.vm.renameText.setTextAndPlaceCursorAtEnd("Trip 2026")
        settle()
        assertTrue(s.vm.canRename.value)
        s.vm.onRenameConfirm()
        settle()

        assertEquals(listOf("Trip 2026"), s.edit.renamed)
        assertNull(s.vm.state.value.dialog)
    }

    @Test
    fun `an admin promotes, demotes and removes other members`() = runTest {
        val s = setup()
        val bob = s.vm.state.value.members.first { it.userId == "bob" }
        val myself = s.vm.state.value.members.first { it.isMe }

        s.vm.onMemberClick(myself)
        assertNull(s.vm.state.value.dialog, "no actions on yourself")
        s.vm.onMemberClick(bob)
        assertEquals(GroupInfoDialog.MemberActions(bob), s.vm.state.value.dialog)

        s.vm.onSetAdmin(bob, true)
        settle()
        s.vm.onSetAdmin(bob, false)
        settle()
        s.vm.onRemoveClick(bob)
        assertEquals(GroupInfoDialog.ConfirmRemove(bob), s.vm.state.value.dialog)
        s.vm.onRemoveConfirm(bob)
        settle()

        assertEquals(listOf("promote bob", "demote bob", "remove bob"), s.manage.calls)
    }

    @Test
    fun `a failed change shows its error and a new photo is uploaded`() = runTest {
        val s = setup()
        s.manage.result = GroupResult.Failed(GroupError.NotAllowed)
        s.vm.onLeaveClick()
        s.vm.onLeaveConfirm()
        settle()
        assertEquals("Only group admins can do that.", s.vm.state.value.error)

        s.vm.onIconPicked("file://p.jpg")
        settle()
        assertEquals(listOf("file://p.jpg"), s.edit.icons)
        assertFalse(s.vm.state.value.isUploadingPhoto)
    }

    @Test
    fun `after leaving, the screen shows you are no longer a member`() = runTest {
        val s = setup()
        s.group.value.value = testGroup(members = arrayOf("alice", "bob"))
        settle()

        assertFalse(s.vm.state.value.isMember)
        assertFalse(s.vm.state.value.isAdmin)
        assertEquals(2, s.vm.state.value.memberCount)
    }
}
