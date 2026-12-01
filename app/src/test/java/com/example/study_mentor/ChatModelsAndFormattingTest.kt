package com.example.study_mentor

import com.example.study_mentor.data.ChatMessage
import com.example.study_mentor.data.ChatSession
import com.example.study_mentor.ui.ChatViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatModelsAndFormattingTest {

    @Test
    fun chatMessage_initializesWithUniqueNonBlankIdsAndValidDefaultTimestamps() {
        val before = System.currentTimeMillis()
        val first = ChatMessage(role = "user", text = "Hello")
        val second = ChatMessage(role = "ai", text = "Hi there")
        val after = System.currentTimeMillis()

        assertTrue(first.id.isNotBlank())
        assertTrue(second.id.isNotBlank())
        assertNotEquals(first.id, second.id)
        assertTrue(first.timestamp in before..after)
        assertTrue(second.timestamp in before..after)
        assertEquals("user", first.role)
        assertEquals("Hello", first.text)
    }

    @Test
    fun chatSession_initializesWithGivenIdTitleAndTimestamp() {
        val timestamp = 1_700_000_000_000L
        val session = ChatSession(
            id = "session-001",
            title = "Calculus Derivatives",
            createdAt = timestamp
        )

        assertEquals("session-001", session.id)
        assertEquals("Calculus Derivatives", session.title)
        assertEquals(timestamp, session.createdAt)
    }

    @Test
    fun sanitizeAiText_stripsMarkdownAndLatexDelimitersWhilePreservingVietnameseMathAndEmojis() {
        val raw = "### **Lời giải**: Ta có \\(a ⊥ b\\) và \\[c ∥ d\\] ⇒ kết quả đúng! 🎉"

        val sanitized = ChatViewModel.sanitizeAiText(raw)

        assertEquals(" Lời giải: Ta có a ⊥ b và c ∥ d ⇒ kết quả đúng! 🎉", sanitized)
    }

    @Test
    fun generateSessionTitle_extractsFirstFiveWordsAndFallsBackWhenBlank() {
        val longPrompt = "  Giải   phương trình bậc hai x^2 - 5x + 6 = 0 chi tiết  "
        val shortTitle = ChatViewModel.generateSessionTitle(longPrompt)
        val blankTitle = ChatViewModel.generateSessionTitle("    ")

        assertEquals("Giải phương trình bậc hai", shortTitle)
        assertEquals("New Image Chat", blankTitle)
    }
}
