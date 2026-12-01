package com.example.study_mentor

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.example.study_mentor.data.ChatMessage
import com.example.study_mentor.data.FirestoreChatRepository
import com.example.study_mentor.data.UserStatisticsRepository
import com.example.study_mentor.ui.ChatViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockAuth: FirebaseAuth
    private lateinit var mockRepository: FirestoreChatRepository
    private lateinit var mockStatisticsRepository: UserStatisticsRepository
    private lateinit var viewModel: ChatViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mockAuth = mockk(relaxed = true)
        mockRepository = mockk(relaxed = true)
        mockStatisticsRepository = mockk(relaxed = true)
        every { mockAuth.currentUser } returns null

        viewModel = ChatViewModel(
            auth = mockAuth,
            repository = mockRepository,
            statisticsRepository = mockStatisticsRepository
        )
    }

    @After
    fun tearDown() {
        unmockkObject(OpenAIApiClient)
        Dispatchers.resetMain()
    }

    @Test
    fun initialUiState_hasExpectedDefaults() {
        val state = viewModel.uiState.value

        assertTrue(state.messages.isEmpty())
        assertFalse(state.isLoading)
        assertNull(state.currentSessionId)
        assertNull(state.errorMessage)
    }

    @Test
    fun sendMessage_withBlankTextAndNoImage_doesNothing() = runTest(testDispatcher) {
        viewModel.sendMessage("    ")

        val state = viewModel.uiState.value
        assertTrue(state.messages.isEmpty())
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
    }

    @Test
    fun startNewChat_resetsSessionMessagesErrorAndSelectedImage() = runTest(testDispatcher) {
        val mockUser = mockk<FirebaseUser> {
            every { uid } returns "uid-1"
        }
        every { mockAuth.currentUser } returns mockUser
        every { mockRepository.getMessagesForSession("uid-1", "session-99") } returns flowOf(
            listOf(ChatMessage(role = "user", text = "Explain gravity"))
        )

        val mockUri = mockk<Uri>(relaxed = true)
        val mockResolver = mockk<ContentResolver> {
            every { openInputStream(mockUri) } returns null
        }
        val mockContext = mockk<Context> {
            every { contentResolver } returns mockResolver
        }

        viewModel.loadSession("session-99")
        viewModel.onImageSelected(mockUri, mockContext)
        viewModel.setInputText("Follow-up question")

        assertEquals("session-99", viewModel.uiState.value.currentSessionId)
        assertEquals(1, viewModel.uiState.value.messages.size)
        assertEquals(mockUri, viewModel.uiState.value.selectedImageUri)

        viewModel.startNewChat()

        val state = viewModel.uiState.value
        assertNull(state.currentSessionId)
        assertTrue(state.messages.isEmpty())
        assertNull(state.errorMessage)
        assertNull(state.selectedImageUri)
        assertNull(state.selectedImageBase64)
        assertEquals("", state.inputText)
    }

    @Test
    fun clearSelectedImage_resetsSelectedImageUriAndBase64ToNull() = runTest(testDispatcher) {
        val mockUri = mockk<Uri>(relaxed = true)
        val mockResolver = mockk<ContentResolver> {
            every { openInputStream(mockUri) } returns null
        }
        val mockContext = mockk<Context> {
            every { contentResolver } returns mockResolver
        }

        viewModel.onImageSelected(mockUri, mockContext)
        assertEquals(mockUri, viewModel.uiState.value.selectedImageUri)

        viewModel.clearSelectedImage()

        assertNull(viewModel.uiState.value.selectedImageUri)
        assertNull(viewModel.uiState.value.selectedImageBase64)
    }

    @Test
    fun clearError_setsErrorMessageBackToNull() = runTest(testDispatcher) {
        mockkObject(OpenAIApiClient)
        every { OpenAIApiClient.askQuestion(any(), any(), any(), any()) } returns flow {
            throw RuntimeException("Network unavailable")
        }

        viewModel.sendMessage("What is Newton's second law?")
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.errorMessage)
    }
}
