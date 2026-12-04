package com.techullurgy.howzapp.feature.chats.presentation.impl.starred

import com.techullurgy.howzapp.feature.chats.presentation.impl.common.ConversationJumps
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeMessageActions
import com.techullurgy.howzapp.feature.chats.presentation.impl.FakeObserveUsers
import com.techullurgy.howzapp.feature.chats.presentation.impl.ownerOf
import com.techullurgy.howzapp.feature.chats.presentation.impl.settle
import com.techullurgy.howzapp.feature.chats.presentation.impl.testUser
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class StarredMessagesViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun message(id: String, sender: String, text: String) = ConversationMessage(
        id = ConversationMessageId(id), conversationId = ConversationId("c1"), seqNo = id.removePrefix("m").toLong(),
        senderId = UserId(sender), content = TextMessage(text), timestamp = Clock.System.now(), status = null, starred = true,
    )

    @Test
    fun `starred messages show sender names and unstarring sends it for that message`() = runTest {
        val actions = FakeMessageActions()
        actions.starred.value = listOf(message("m2", "me", "Note to self"), message("m1", "alice", "Door code 4821"))
        val me = testUser("me", "Me", UserExistType.OWNER)
        val vm = StarredMessagesViewModel(actions.observeStarred, FakeObserveUsers(me, testUser("alice")), ownerOf(me), actions.star, ConversationJumps(), "c1")
        backgroundScope.launch { vm.state.collect {} }
        settle()

        assertEquals(listOf("You" to "Note to self", "Alice" to "Door code 4821"), vm.state.value.items.map { it.senderName to it.preview })
        assertEquals("Today", vm.state.value.items.first().dayLabel)

        vm.onUnstar(vm.state.value.items.last())
        settle()
        assertEquals(listOf("unstar m1"), actions.calls)
    }

    @Test
    fun `tapping a starred message asks the chat to show it, once`() = runTest {
        val actions = FakeMessageActions()
        actions.starred.value = listOf(message("m1", "alice", "Door code 4821"))
        val jumps = ConversationJumps()
        val me = testUser("me", "Me", UserExistType.OWNER)
        val vm = StarredMessagesViewModel(actions.observeStarred, FakeObserveUsers(me, testUser("alice")), ownerOf(me), actions.star, jumps, "c1")
        backgroundScope.launch { vm.state.collect {} }
        settle()

        vm.onOpen(vm.state.value.items.single())

        assertEquals("m1", jumps.take("c1"))
        assertEquals(null, jumps.take("c1"))
    }
}
