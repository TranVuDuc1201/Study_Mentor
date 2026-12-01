package com.example.study_mentor.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.study_mentor.data.ChatSession
import com.example.study_mentor.data.FirestoreChatRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Connects Library UI to existing Firestore chat-history backend. */
class LibraryViewModel(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val repository: FirestoreChatRepository = FirestoreChatRepository()
) : ViewModel() {

    private val _sessions = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessions: StateFlow<List<ChatSession>> = _sessions.asStateFlow()

    private val _deletingSessionIds = MutableStateFlow<Set<String>>(emptySet())
    val deletingSessionIds: StateFlow<Set<String>> = _deletingSessionIds.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var sessionsJob: Job? = null
    private var observingUid: String? = null

    fun fetchSessions() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            sessionsJob?.cancel()
            sessionsJob = null
            observingUid = null
            _sessions.value = emptyList()
            return
        }
        if (sessionsJob?.isActive == true && observingUid == uid) return
        sessionsJob?.cancel()
        observingUid = uid
        _sessions.value = emptyList()
        sessionsJob = viewModelScope.launch {
            try {
                repository.getChatSessions(uid).collect { items ->
                    _sessions.value = items
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Không tải được lịch sử chat. Vui lòng thử lại."
            }
        }
    }

    /** Deletes only the selected session owned by the currently signed-in user. */
    fun deleteSession(sessionId: String) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _errorMessage.value = "Bạn cần đăng nhập để xóa cuộc trò chuyện."
            return
        }
        if (sessionId.isBlank() || sessionId in _deletingSessionIds.value) return

        _deletingSessionIds.update { it + sessionId }
        viewModelScope.launch {
            try {
                repository.deleteSession(uid, sessionId)
                // getChatSessions() is a live Firestore listener; it refreshes the UI.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Không xóa được cuộc trò chuyện. Kiểm tra mạng hoặc quyền Firebase."
            } finally {
                _deletingSessionIds.update { it - sessionId }
            }
        }
    }

    fun dismissError() {
        _errorMessage.value = null
    }
}
