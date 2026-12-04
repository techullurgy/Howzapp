package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeStatusInteractions
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeUsers
import com.techullurgy.howzapp.feature.status.presentation.impl.FixedClock
import com.techullurgy.howzapp.feature.status.presentation.impl.Now
import com.techullurgy.howzapp.feature.status.presentation.impl.user

@OptIn(ExperimentalCoroutinesApi::class, kotlin.time.ExperimentalTime::class)
class StatusItemViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class Setup(val vm: StatusItemViewModel, val interactions: FakeStatusInteractions, val finished: MutableList<Unit>)

    private fun TestScope.setup(
        durationMs: Long = 1_000,
        isOwn: Boolean = false,
        users: FakeUsers = FakeUsers(),
    ): Setup {
        val interactions = FakeStatusInteractions()
        val vm = StatusItemViewModel(
            markStatusAsViewedUseCase = interactions.markViewed,
            observeStatusViewersUseCase = interactions.observeViewers,
            refreshStatusViewersUseCase = interactions.refreshViewers,
            observeUsersUseCase = users,
            statusId = "s1",
            durationMs = durationMs,
            isOwn = isOwn,
            clock = FixedClock,
            timeSource = testScheduler.timeSource
        )
        val finished = mutableListOf<Unit>()
        backgroundScope.launch { vm.finished.collect { finished += it } }
        return Setup(vm, interactions, finished)
    }

    private fun TestScope.elapse(ms: Long) {
        advanceTimeBy(ms.milliseconds)
        runCurrent()
    }

    // --- Progress ---

    @Test
    fun `when the status is not the current one then its progress does not move`() = runTest {
        val vm = setup().vm

        elapse(2_000)

        assertEquals(0f, vm.progress.value)
    }

    @Test
    fun `when it is the current one then progress runs over its duration and then finishes once`() = runTest {
        val s = setup(durationMs = 1_000)
        s.vm.setActive(true)
        runCurrent()

        elapse(500)
        assertEquals(0.5f, s.vm.progress.value, 0.04f)
        assertTrue(s.finished.isEmpty())

        elapse(600)
        assertEquals(1f, s.vm.progress.value)
        assertEquals(1, s.finished.size)

        elapse(5_000)
        assertEquals(1, s.finished.size)
    }

    @Test
    fun `when a finger is pressed then it holds and releasing continues from the same point`() = runTest {
        val s = setup(durationMs = 1_000)
        s.vm.setActive(true)
        runCurrent()
        elapse(400)
        val atPress = s.vm.progress.value

        s.vm.setPressed(true)
        elapse(3_000)
        assertEquals(atPress, s.vm.progress.value)
        assertTrue(s.vm.state.value.isPaused.also { })

        s.vm.setPressed(false)
        elapse(300)
        assertEquals(atPress + 0.3f, s.vm.progress.value, 0.05f)
        assertTrue(s.finished.isEmpty())

        elapse(400)
        assertEquals(1, s.finished.size)
    }

    @Test
    fun `when the viewers sheet is open then the progress is held`() = runTest {
        val s = setup(durationMs = 1_000, isOwn = true)
        s.vm.setActive(true)
        runCurrent()
        elapse(300)
        val before = s.vm.progress.value

        s.vm.setViewersSheetVisible(true)
        elapse(2_000)
        assertEquals(before, s.vm.progress.value)

        s.vm.setViewersSheetVisible(false)
        elapse(800)
        assertEquals(1, s.finished.size)
    }

    @Test
    fun `when the media is buffering then the progress waits for it`() = runTest {
        val s = setup(durationMs = 1_000)
        s.vm.setBuffering(true)
        s.vm.setActive(true)
        runCurrent()

        elapse(3_000)
        assertEquals(0f, s.vm.progress.value)
        assertTrue(s.vm.isRunning.value) // still meant to play; it just is not ready

        s.vm.setBuffering(false)
        elapse(1_100)
        assertEquals(1, s.finished.size)
    }

    @Test
    fun `when the page stops being current then the progress holds`() = runTest {
        val s = setup(durationMs = 1_000)
        s.vm.setActive(true)
        runCurrent()
        elapse(300)
        val before = s.vm.progress.value

        s.vm.setActive(false)
        elapse(2_000)

        assertEquals(before, s.vm.progress.value)
        assertFalse(s.vm.isRunning.value)
    }

    @Test
    fun `when restarted then it plays again from the start and can finish again`() = runTest {
        val s = setup(durationMs = 1_000)
        s.vm.setActive(true)
        runCurrent()
        elapse(1_100)
        assertEquals(1, s.finished.size)

        s.vm.restart()
        assertEquals(0f, s.vm.progress.value)

        // Running state did not change, so the loop is started again by a pause and resume.
        s.vm.setPressed(true)
        s.vm.setPressed(false)
        elapse(1_100)

        assertEquals(2, s.finished.size)
    }

    // --- Watching ---

    @Test
    fun `when a status first runs then it is reported watched once`() = runTest {
        val s = setup()
        runCurrent()
        assertTrue(s.interactions.viewed.isEmpty())

        s.vm.setActive(true)
        runCurrent()
        s.vm.setPressed(true)
        s.vm.setPressed(false)
        runCurrent()

        assertEquals(listOf("s1"), s.interactions.viewed)
    }

    // --- Viewers of an own status ---

    @Test
    fun `when it is an own status then viewers are refreshed and listed newest first with elapsed time`() = runTest {
        val users = FakeUsers(user("bob"), user("cara", name = null))
        val s = setup(isOwn = true, users = users)
        backgroundScope.launch { s.vm.state.collect {} }
        runCurrent()

        s.interactions.viewersOf("s1").value = listOf(
            StatusViewer("bob", Now - 5.minutes),
            StatusViewer("cara", Now - 90.minutes),
            StatusViewer("zed", Now - 10.seconds),
        )
        runCurrent()

        assertEquals(listOf("s1"), s.interactions.refreshed)
        val state = s.vm.state.value
        assertTrue(state.isOwn)
        assertEquals(3, state.viewerCount)
        assertEquals(listOf("Bob", "+91cara", "zed"), state.viewers.map { it.name })
        assertEquals(listOf("5m ago", "1h ago", "just now"), state.viewers.map { it.elapsedText })
    }

    @Test
    fun `when a viewer is stored after the list then their name shows at once`() = runTest {
        val users = FakeUsers()
        val s = setup(isOwn = true, users = users)
        backgroundScope.launch { s.vm.state.collect {} }
        runCurrent()
        s.interactions.viewersOf("s1").value = listOf(StatusViewer("bob", Now - 5.minutes))
        runCurrent()
        assertEquals(listOf("bob"), s.vm.state.value.viewers.map { it.name })

        users.store(user("bob"))
        runCurrent()

        assertEquals(listOf("Bob"), s.vm.state.value.viewers.map { it.name })
    }

    @Test
    fun `when it is someone else's status then no viewers are loaded`() = runTest {
        val s = setup(isOwn = false)
        backgroundScope.launch { s.vm.state.collect {} }
        runCurrent()

        assertTrue(s.interactions.refreshed.isEmpty())
        assertFalse(s.vm.state.value.isOwn)
        assertEquals(0, s.vm.state.value.viewerCount)
    }

    @Test
    fun `when the viewers sheet is opened then the state says so`() = runTest {
        val s = setup(isOwn = true)
        backgroundScope.launch { s.vm.state.collect {} }
        runCurrent()

        s.vm.setViewersSheetVisible(true)
        runCurrent()
        assertTrue(s.vm.state.value.isViewersSheetVisible)

        s.vm.setViewersSheetVisible(false)
        runCurrent()
        assertFalse(s.vm.state.value.isViewersSheetVisible)
    }
}
