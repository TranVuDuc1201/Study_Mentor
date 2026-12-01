package com.example.study_mentor

import com.example.study_mentor.data.UserStatisticsRepository
import com.example.study_mentor.ui.QuizViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizAndGamificationTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var quizViewModel: QuizViewModel
    private lateinit var statisticsRepository: UserStatisticsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        quizViewModel = QuizViewModel()
        statisticsRepository = UserStatisticsRepository(
            db = mockk<FirebaseFirestore>(relaxed = true),
            auth = mockk<FirebaseAuth>(relaxed = true)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectingAndEvaluatingCorrectAnswer_marksAnswerEvaluatedWithSuccessFeedback() {
        quizViewModel.selectAnswer(index = 2)
        quizViewModel.evaluateAnswer(isCorrect = true, correctAnswer = "Photosynthesis")

        val state = quizViewModel.state.value
        assertEquals(2, state.selectedAnswerIndex)
        assertTrue(state.isAnswerEvaluated)
        assertTrue(state.showFeedback)
        assertEquals("Correct! 🎉", state.feedbackMessage)
    }

    @Test
    fun selectingAndEvaluatingIncorrectAnswer_marksAnswerIncorrectWithExpectedFeedback() {
        quizViewModel.selectAnswer(index = 0)
        quizViewModel.evaluateAnswer(isCorrect = false, correctAnswer = "Mitosis")

        val state = quizViewModel.state.value
        assertEquals(0, state.selectedAnswerIndex)
        assertTrue(state.isAnswerEvaluated)
        assertTrue(state.showFeedback)
        assertEquals("Incorrect answer. Correct answer: Mitosis", state.feedbackMessage)
    }

    @Test
    fun nextQuestion_advancesIndexAndResetsAllPreviousFeedbackStates() {
        quizViewModel.selectAnswer(index = 1)
        quizViewModel.evaluateAnswer(isCorrect = true, correctAnswer = "42")

        assertEquals(0, quizViewModel.state.value.currentQuestionIndex)
        assertTrue(quizViewModel.state.value.isAnswerEvaluated)
        assertTrue(quizViewModel.state.value.showFeedback)

        quizViewModel.nextQuestion(totalQuestions = 5)

        val state = quizViewModel.state.value
        assertEquals(1, state.currentQuestionIndex)
        assertEquals(-1, state.selectedAnswerIndex)
        assertFalse(state.isAnswerEvaluated)
        assertNull(state.feedbackMessage)
        assertFalse(state.showFeedback)
    }

    @Test
    fun gamificationXpAndLevelProgression_computesExpectedLevelsThresholdsAndProgress() {
        // Verify XP thresholds: 25 * (level - 1) * (level + 2)
        assertEquals(0L, statisticsRepository.getXpRequiredForLevel(1))
        assertEquals(100L, statisticsRepository.getXpRequiredForLevel(2))
        assertEquals(250L, statisticsRepository.getXpRequiredForLevel(3))
        assertEquals(700L, statisticsRepository.getXpRequiredForLevel(5))

        // Verify level calculation across boundaries and negative XP guard
        assertEquals(1, statisticsRepository.calculateLevel(-50L))
        assertEquals(1, statisticsRepository.calculateLevel(0L))
        assertEquals(1, statisticsRepository.calculateLevel(99L))
        assertEquals(2, statisticsRepository.calculateLevel(100L))
        assertEquals(3, statisticsRepository.calculateLevel(250L))
        assertEquals(5, statisticsRepository.calculateLevel(700L))

        // Verify progress within a level
        assertEquals(0f, statisticsRepository.calculateProgress(-10L), 0.001f)
        assertEquals(0.5f, statisticsRepository.calculateProgress(50L), 0.001f)
        assertEquals(0.5f, statisticsRepository.calculateProgress(175L), 0.001f)
    }
}
