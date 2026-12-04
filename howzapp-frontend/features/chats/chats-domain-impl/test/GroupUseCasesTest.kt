package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.CreateGroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupException
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.ParticipantInfo
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.GroupRepository
import com.techullurgy.howzapp.feature.chats.domain.impl.FakeUserLookup
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class GroupUseCasesTest {

    private fun group(vararg members: String, title: String = "Trip") = Conversation.Group(
        conversationId = "g1",
        title = title,
        avatarUrl = null,
        createdAt = Instant.fromEpochMilliseconds(0),
        participants = members.mapIndexed { i, id ->
            ParticipantInfo(id, Instant.fromEpochMilliseconds(0), if (i == 0) GroupParticipantType.ADMIN else GroupParticipantType.MEMBER)
        },
    )

    private val saved = mutableListOf<Conversation>()
    private val conversations = mock<ConversationRepository> {
        everySuspend { saveConversation(any()) } calls { saved += it.args[0] as Conversation }
    }

    private fun failure(error: GroupError) = Result.failure<Nothing>(GroupException(error))

    @Test
    fun `create trims the name, sends distinct members and stores the group with its members`() = runTest {
        val groups = mock<GroupRepository> {
            everySuspend { createGroup("Trip", listOf(UserId("bob"), UserId("cid")), "file://i") } returns Result.success(group("me", "bob", "cid"))
        }
        val users = FakeUserLookup()

        val result = DefaultCreateGroupUseCase(groups, conversations, users)("  Trip ", listOf(UserId("bob"), UserId("cid"), UserId("bob")), "file://i")

        assertEquals(CreateGroupResult.Created("g1"), result)
        assertEquals(listOf(UserId("me"), UserId("bob"), UserId("cid")), users.requested.single())
        assertEquals(listOf<Conversation>(group("me", "bob", "cid")), saved)
    }

    @Test
    fun `create refuses a blank or too long name and no members without calling the server`() = runTest {
        val groups = mock<GroupRepository>()
        val create = DefaultCreateGroupUseCase(groups, conversations, FakeUserLookup())

        assertEquals(CreateGroupResult.Failed(GroupError.Rejected), create(" ", listOf(UserId("bob"))))
        assertEquals(CreateGroupResult.Failed(GroupError.Rejected), create("x".repeat(101), listOf(UserId("bob"))))
        assertEquals(CreateGroupResult.Failed(GroupError.Rejected), create("Trip", emptyList()))
        verifySuspend(VerifyMode.not) { groups.createGroup(any(), any(), any()) }
    }

    @Test
    fun `a created group whose members can't all be stored is still created, and left for the sync`() = runTest {
        val groups = mock<GroupRepository> {
            everySuspend { createGroup(any(), any(), any()) } returns Result.success(group("me", "bob"))
        }

        val result = DefaultCreateGroupUseCase(groups, conversations, FakeUserLookup(unreachable = setOf("bob")))("Trip", listOf(UserId("bob")))

        assertEquals(CreateGroupResult.Created("g1"), result)
        assertEquals(emptyList(), saved)
    }

    @Test
    fun `rename and photo changes store the server's group, failures say why`() = runTest {
        val groups = mock<GroupRepository> {
            everySuspend { renameGroup("g1", "New") } returns Result.success(group("me", title = "New"))
            everySuspend { changeGroupIcon("g1", "file://p") } returns failure(GroupError.UploadFailed)
        }
        val edit = DefaultEditGroupUseCase(groups, conversations, FakeUserLookup())

        assertEquals(GroupResult.Done, edit.rename("g1", " New "))
        assertEquals(GroupResult.Failed(GroupError.UploadFailed), edit.changeIcon("g1", "file://p"))
        assertEquals(listOf<Conversation>(group("me", title = "New")), saved)
    }

    private fun owner(id: String?) = object : ObtainOwnerUserUseCase {
        override suspend fun invoke(): User? = id?.let { User(UserId(it), null, UserExistType.OWNER, "+1", "Me", UserOnlineStatus.None) }
    }

    @Test
    fun `adding stops at the first failure and the group is fetched again either way`() = runTest {
        val groups = mock<GroupRepository> {
            everySuspend { addMember("g1", UserId("bob")) } returns Result.success(Unit)
            everySuspend { addMember("g1", UserId("cid")) } returns failure(GroupError.GroupFull)
        }
        everySuspendRefresh(group("me", "bob"))

        val result = DefaultManageGroupMembersUseCase(groups, conversations, FakeUserLookup(), owner("me"))
            .add("g1", listOf(UserId("bob"), UserId("cid"), UserId("dan")))

        assertEquals(GroupResult.Failed(GroupError.GroupFull), result)
        verifySuspend(VerifyMode.not) { groups.addMember("g1", UserId("dan")) }
        assertEquals(listOf<Conversation>(group("me", "bob")), saved)
    }

    @Test
    fun `remove and admin changes refresh the stored group, a refusal keeps it`() = runTest {
        val groups = mock<GroupRepository> {
            everySuspend { setAdmin("g1", UserId("bob"), true) } returns Result.success(Unit)
            everySuspend { removeMember("g1", UserId("bob")) } returns failure(GroupError.NotAllowed)
        }
        everySuspendRefresh(group("me", "bob"))
        val manage = DefaultManageGroupMembersUseCase(groups, conversations, FakeUserLookup(), owner("me"))

        assertEquals(GroupResult.Done, manage.setAdmin("g1", UserId("bob"), admin = true))
        assertEquals(GroupResult.Failed(GroupError.NotAllowed), manage.remove("g1", UserId("bob")))
        assertEquals(1, saved.size)
    }

    @Test
    fun `leaving removes you from the stored group`() = runTest {
        val groups = mock<GroupRepository> {
            everySuspend { removeMember("g1", UserId("me")) } returns Result.success(Unit)
        }
        everySuspend { conversations.findConversation("g1") } returns group("me", "bob")

        val result = DefaultManageGroupMembersUseCase(groups, conversations, FakeUserLookup(), owner("me")).leave("g1")

        assertEquals(GroupResult.Done, result)
        assertEquals(listOf("bob"), (saved.single() as Conversation.Group).participants.map { it.userId })
    }

    private fun everySuspendRefresh(group: Conversation.Group) {
        everySuspend { conversations.fetchConversationFromServer("g1") } returns Result.success(group)
    }
}
