package com.example.study_mentor

import com.example.study_mentor.data.ChatSession
import com.example.study_mentor.data.FirestoreChatRepository
import com.example.study_mentor.ui.LibraryViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockAuth: FirebaseAuth
    private lateinit var mockRepository: FirestoreChatRepository
    private lateinit var viewModel: LibraryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mockAuth = mockk(relaxed = true)
        mockRepository = mockk(relaxed = true)
        viewModel = LibraryViewModel(
            auth = mockAuth,
            repository = mockRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun fetchSessions_whenUserAuthenticated_collectsAndExposesSessionsFromRepository() = runTest(testDispatcher) {
        val mockUser = mockk<FirebaseUser> {
            every { uid } returns "user-123"
        }
        val expectedSessions = listOf(
            ChatSession(id = "s1", title = "Linear Algebra Basics", createdAt = 2_000L),
            ChatSession(id = "s2", title = "Organic Chemistry Reactions", createdAt = 1_000L)
        )
        every { mockAuth.currentUser } returns mockUser
        every { mockRepository.getChatSessions("user-123") } returns flowOf(expectedSessions)

        viewModel.fetchSessions()

        assertEquals(expectedSessions, viewModel.sessions.value)
        verify(exactly = 1) { mockRepository.getChatSessions("user-123") }
    }

    @Test
    fun fetchSessions_whenUserIsNull_keepsSessionsEmptyAndDoesNotQueryFirestore() = runTest(testDispatcher) {
        every { mockAuth.currentUser } returns null

        viewModel.fetchSessions()

        assertTrue(viewModel.sessions.value.isEmpty())
        verify(exactly = 0) { mockRepository.getChatSessions(any()) }
    }
}
