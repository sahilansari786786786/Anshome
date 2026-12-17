package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AnswerHomeApplication
import com.example.ai.AiEnginePreference
import com.example.ai.AiProviderId
import com.example.ai.AnswerRewriteMode
import com.example.ai.ProviderStatus
import com.example.auth.AuthActionResult
import com.example.auth.GoogleReadyState
import com.example.auth.UserSession
import com.example.data.AnswerEntity
import com.example.data.AnswerRepository
import com.example.data.ChatMessageEntity
import com.example.data.FriendEntity
import com.example.data.FriendRepository
import com.example.feedback.DeviceBrandProfile
import com.example.feedback.FeedbackSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val CLASS_OPTIONS = listOf(
  "Class 6",
  "Class 7",
  "Class 8",
  "Class 9",
  "Class 10",
  "Class 11",
  "Class 12",
  "College",
  "General",
)

val SUBJECT_OPTIONS = listOf(
  "All Subjects",
  "Math",
  "Physics",
  "Chemistry",
  "Biology",
  "Computer Science",
  "History",
  "English",
  "Economics",
)

enum class LibraryFilter(val label: String) {
  ALL("All"),
  BOOKMARKED("Saved"),
  BRIEF("Briefs"),
  VISION("With Photo"),
}

data class MainUiState(
  val session: UserSession = UserSession(),
  val sessionLoaded: Boolean = false,
  val answers: List<AnswerEntity> = emptyList(),
  val providerStatuses: List<ProviderStatus> = emptyList(),
  val nextProviderIndex: Int = 0,
  val googleReadyState: GoogleReadyState = GoogleReadyState(),
  val supabaseConfigured: Boolean = false,
  val isAuthBusy: Boolean = false,
  val authMessage: String? = null,
  val authIsError: Boolean = false,
  val promptText: String = "",
  val selectedImageUri: Uri? = null,
  val structuredMode: Boolean = false,
  val selectedClass: String = "Class 10",
  val selectedSubject: String = "All Subjects",
  val replyToAnswerSnippet: String? = null,
  val isAsking: Boolean = false,
  val rewritingAnswerId: Long? = null,
  val activeTryingProvider: AiProviderId? = null,
  val askError: String? = null,
  val searchQuery: String = "",
  val selectedFilter: LibraryFilter = LibraryFilter.ALL,
  val friends: List<FriendEntity> = emptyList(),
  val discoverablePeople: List<FriendEntity> = emptyList(),
  val cloudDiscoverResults: List<FriendEntity> = emptyList(),
  val allMessages: List<ChatMessageEntity> = emptyList(),
  val friendSearchQuery: String = "",
  val activeChatFriendId: Long? = null,
  val activeChatMessages: List<ChatMessageEntity> = emptyList(),
  val chatMessageDraft: String = "",
  val chatImageUri: Uri? = null,
  val replyToChatMessage: ChatMessageEntity? = null,
  val enginePreference: AiEnginePreference = AiEnginePreference.AUTO,
  val feedbackSettings: FeedbackSettings = FeedbackSettings(),
  val detectedBrandProfile: DeviceBrandProfile = DeviceBrandProfile.SAMSUNG,
) {
  val configuredProviderCount: Int
    get() = providerStatuses.count { it.configured }

  val readyProviderCount: Int
    get() = providerStatuses.count { it.configured && !it.coolingDown }

  val geminiConfigured: Boolean
    get() = isEngineConfigured(AiEnginePreference.GEMINI)

  fun isEngineConfigured(preference: AiEnginePreference): Boolean {
    val id = preference.providerId ?: return readyProviderCount > 0
    return providerStatuses.any { it.id == id && it.configured }
  }

  val activeChatFriend: FriendEntity?
    get() = friends.firstOrNull { it.id == activeChatFriendId }

  val filteredFriends: List<FriendEntity>
    get() = FriendRepository.filterAndSortPeople(
      people = friends,
      query = friendSearchQuery,
    )

  val filteredDiscoverablePeople: List<FriendEntity>
    get() {
      val addedNames = friends.map { it.name.trim().lowercase() }.toSet()
      val merged = (discoverablePeople + cloudDiscoverResults)
        .distinctBy { it.name.trim().lowercase() }
      return FriendRepository.filterAndSortPeople(
        people = merged,
        query = friendSearchQuery,
        excludeNamesLower = addedNames,
      )
    }

  val filteredAnswers: List<AnswerEntity>
    get() {
      val q = searchQuery.trim().lowercase()
      return answers.filter { item ->
        val matchesFilter = when (selectedFilter) {
          LibraryFilter.ALL -> true
          LibraryFilter.BOOKMARKED -> item.isBookmarked
          LibraryFilter.BRIEF -> item.isStructured
          LibraryFilter.VISION -> !item.imageUriString.isNullOrBlank()
        }
        val matchesSearch = q.isEmpty() ||
          item.question.lowercase().contains(q) ||
          item.answerText.lowercase().contains(q) ||
          item.summary.lowercase().contains(q) ||
          item.topic.lowercase().contains(q) ||
          item.studentClass.lowercase().contains(q) ||
          item.subject.lowercase().contains(q)
        matchesFilter && matchesSearch
      }
    }
}

private data class LocalFormState(
  val googleReadyState: GoogleReadyState = GoogleReadyState(),
  val isAuthBusy: Boolean = false,
  val authMessage: String? = null,
  val authIsError: Boolean = false,
  val promptText: String = "",
  val selectedImageUri: Uri? = null,
  val structuredMode: Boolean = false,
  val selectedClass: String = "Class 10",
  val selectedSubject: String = "All Subjects",
  val replyToAnswerSnippet: String? = null,
  val isAsking: Boolean = false,
  val rewritingAnswerId: Long? = null,
  val activeTryingProvider: AiProviderId? = null,
  val askError: String? = null,
  val searchQuery: String = "",
  val selectedFilter: LibraryFilter = LibraryFilter.ALL,
  val friendSearchQuery: String = "",
  val cloudDiscoverResults: List<FriendEntity> = emptyList(),
  val chatMessageDraft: String = "",
  val chatImageUri: Uri? = null,
  val replyToChatMessage: ChatMessageEntity? = null,
  val enginePreference: AiEnginePreference = AiEnginePreference.AUTO,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as AnswerHomeApplication
  private val aiRouter = app.aiRouter
  private val answerRepo = app.answerRepository
  private val friendRepo = app.friendRepository
  private val authRepo = app.authRepository
  private val sessionPrefs = app.sessionPreferences
  private val feedbackManager = app.feedbackManager

  private val localState = MutableStateFlow(LocalFormState())
  private val sessionLoaded = MutableStateFlow(false)
  private val activeChatFriendId = MutableStateFlow<Long?>(null)
  private var cloudSearchJob: Job? = null

  private val activeChatMessagesFlow = activeChatFriendId.flatMapLatest { friendId ->
    if (friendId == null) flowOf(emptyList()) else friendRepo.observeMessages(friendId)
  }

  private val sessionWithFlag = combine(
    authRepo.sessionFlow,
    sessionLoaded,
    sessionPrefs.feedbackSettingsFlow,
  ) { session, loaded, feedback ->
    Triple(session, loaded, feedback)
  }

  private val routerBundle = combine(
    aiRouter.statuses,
    aiRouter.nextProviderIndex,
  ) { statuses, idx -> statuses to idx }

  private val friendsBundle = combine(
    friendRepo.friendsFlow,
    friendRepo.discoverablePeopleFlow,
    friendRepo.allMessagesFlow,
    activeChatFriendId,
    activeChatMessagesFlow,
  ) { friends, discoverable, allMsgs, activeId, activeMsgs ->
    FiveTuple(friends, discoverable, allMsgs, activeId, activeMsgs)
  }

  val uiState: StateFlow<MainUiState> = combine(
    sessionWithFlag,
    answerRepo.answersFlow,
    routerBundle,
    friendsBundle,
    localState,
  ) { (session, loaded, feedback), answers, (statuses, nextIdx), friendsTuple, local ->
    MainUiState(
      session = session,
      sessionLoaded = loaded,
      answers = answers,
      providerStatuses = statuses,
      nextProviderIndex = nextIdx,
      googleReadyState = local.googleReadyState,
      supabaseConfigured = authRepo.getSupabaseConfig().isReady,
      isAuthBusy = local.isAuthBusy,
      authMessage = local.authMessage,
      authIsError = local.authIsError,
      promptText = local.promptText,
      selectedImageUri = local.selectedImageUri,
      structuredMode = local.structuredMode,
      selectedClass = local.selectedClass,
      selectedSubject = local.selectedSubject,
      replyToAnswerSnippet = local.replyToAnswerSnippet,
      isAsking = local.isAsking,
      rewritingAnswerId = local.rewritingAnswerId,
      activeTryingProvider = local.activeTryingProvider,
      askError = local.askError,
      searchQuery = local.searchQuery,
      selectedFilter = local.selectedFilter,
      friends = friendsTuple.first,
      discoverablePeople = friendsTuple.second,
      cloudDiscoverResults = local.cloudDiscoverResults,
      allMessages = friendsTuple.third,
      friendSearchQuery = local.friendSearchQuery,
      activeChatFriendId = friendsTuple.fourth,
      activeChatMessages = friendsTuple.fifth,
      chatMessageDraft = local.chatMessageDraft,
      chatImageUri = local.chatImageUri,
      replyToChatMessage = local.replyToChatMessage,
      enginePreference = local.enginePreference,
      feedbackSettings = feedback,
      detectedBrandProfile = feedbackManager.currentDetectedBrand(),
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = MainUiState(
      providerStatuses = aiRouter.statuses.value,
      supabaseConfigured = authRepo.getSupabaseConfig().isReady,
      detectedBrandProfile = feedbackManager.currentDetectedBrand(),
    ),
  )

  init {
    viewModelScope.launch {
      friendRepo.ensureDirectorySeeded()
    }
    viewModelScope.launch {
      sessionPrefs.feedbackSettingsFlow.collect { settings ->
        feedbackManager.updateSettings(settings)
      }
    }
    viewModelScope.launch {
      authRepo.sessionFlow.collect { session ->
        sessionLoaded.value = true
        if (session.studentClass.isNotBlank()) {
          localState.update { it.copy(selectedClass = session.studentClass) }
        }
      }
    }
    refreshGoogleReady()
    startCooldownTicker()
  }

  private fun startCooldownTicker() {
    viewModelScope.launch {
      while (true) {
        delay(1_000L)
        if (aiRouter.statuses.value.any { it.coolingDown }) {
          aiRouter.refreshStatuses()
        }
      }
    }
  }

  fun refreshGoogleReady() {
    viewModelScope.launch {
      val state = authRepo.checkGoogleReady()
      localState.update { it.copy(googleReadyState = state) }
    }
  }

  fun buildGoogleOAuthUri(): Uri? = authRepo.buildGoogleOAuthUri()

  fun handleOAuthCallback(uri: Uri, ageVerified18Plus: Boolean) {
    viewModelScope.launch {
      localState.update { it.copy(isAuthBusy = true, authMessage = null) }
      val result = authRepo.handleOAuthRedirect(uri, ageVerified18Plus)
      applyAuthResult(result)
    }
  }

  fun signInWithEmail(email: String, password: String, ageVerified18Plus: Boolean) {
    viewModelScope.launch {
      localState.update { it.copy(isAuthBusy = true, authMessage = null) }
      val result = authRepo.signInWithEmail(email, password, ageVerified18Plus)
      applyAuthResult(result)
    }
  }

  fun signUpWithEmail(email: String, password: String, fullName: String, ageVerified18Plus: Boolean) {
    viewModelScope.launch {
      localState.update { it.copy(isAuthBusy = true, authMessage = null) }
      val result = authRepo.signUpWithEmail(email, password, fullName, ageVerified18Plus)
      applyAuthResult(result)
    }
  }

  fun continueAsGuest(ageVerified18Plus: Boolean) {
    viewModelScope.launch {
      localState.update { it.copy(isAuthBusy = true, authMessage = null) }
      val result = authRepo.continueAsGuest(ageVerified18Plus)
      applyAuthResult(result)
    }
  }

  fun showAuthError(message: String) {
    localState.update { it.copy(authMessage = message, authIsError = true) }
  }

  fun clearAuthMessage() {
    localState.update { it.copy(authMessage = null, authIsError = false) }
  }

  fun signOut() {
    viewModelScope.launch {
      val token = uiState.value.session.accessToken
      authRepo.signOut(token)
      localState.update { it.copy(authMessage = null, authIsError = false) }
    }
  }

  fun updateProfilePhoto(uri: Uri) {
    viewModelScope.launch {
      val saved = AnswerRepository.persistImageLocally(app, uri, "profile_photos") ?: uri.toString()
      sessionPrefs.updateProfile(avatarUrl = saved)
    }
  }

  fun updateProfileDetails(displayName: String, studentClass: String, bio: String) {
    feedbackManager.playTapFeedback()
    viewModelScope.launch {
      sessionPrefs.updateProfile(
        displayName = displayName.trim(),
        studentClass = studentClass,
        bio = bio.trim(),
      )
      localState.update { it.copy(selectedClass = studentClass) }
    }
  }

  fun updateFeedbackSettings(newSettings: FeedbackSettings, playPreview: Boolean = true) {
    feedbackManager.updateSettings(newSettings)
    if (playPreview) {
      feedbackManager.playTapFeedback(newSettings)
    }
    viewModelScope.launch {
      sessionPrefs.updateFeedbackSettings(newSettings)
    }
  }

  fun testFeedback(settingsOverride: FeedbackSettings = uiState.value.feedbackSettings) {
    feedbackManager.updateSettings(settingsOverride)
    feedbackManager.playTestDemo(settingsOverride)
  }

  fun playTapFeedback() {
    feedbackManager.playTapFeedback()
  }

  private fun applyAuthResult(result: AuthActionResult) {
    when (result) {
      is AuthActionResult.Success -> {
        localState.update { it.copy(isAuthBusy = false, authMessage = null, authIsError = false) }
      }
      is AuthActionResult.ConfirmationRequired -> {
        localState.update {
          it.copy(isAuthBusy = false, authMessage = result.message, authIsError = false)
        }
      }
      is AuthActionResult.Error -> {
        localState.update {
          it.copy(isAuthBusy = false, authMessage = result.message, authIsError = true)
        }
      }
    }
  }

  fun updatePrompt(value: String) {
    localState.update { it.copy(promptText = value, askError = null) }
  }

  fun setSelectedImage(uri: Uri?) {
    localState.update { it.copy(selectedImageUri = uri, askError = null) }
  }

  fun setStructuredMode(enabled: Boolean) {
    localState.update { it.copy(structuredMode = enabled) }
  }

  fun selectClass(studentClass: String) {
    localState.update { it.copy(selectedClass = studentClass) }
  }

  fun selectSubject(subject: String) {
    localState.update { it.copy(selectedSubject = subject) }
  }

  fun selectEnginePreference(preference: AiEnginePreference) {
    localState.update { it.copy(enginePreference = preference, askError = null) }
  }

  fun setReplyToAnswer(answer: AnswerEntity?) {
    val snippet = answer?.let {
      "${it.question}: ${it.answerText.take(120)}"
    }
    localState.update { it.copy(replyToAnswerSnippet = snippet) }
  }

  fun submitQuestion(overridePrompt: String? = null) {
    val current = localState.value
    if (current.isAsking) return
    val prompt = (overridePrompt ?: current.promptText).trim()
    val image = if (overridePrompt != null) null else current.selectedImageUri
    if (prompt.isEmpty() && image == null) {
      localState.update { it.copy(askError = "Enter a question or attach an image to analyze.") }
      return
    }

    viewModelScope.launch {
      localState.update {
        it.copy(
          isAsking = true,
          askError = null,
          activeTryingProvider = null,
          promptText = overridePrompt ?: it.promptText,
        )
      }

      val preferred = current.enginePreference.providerId

      val result = answerRepo.askQuestion(
        question = prompt,
        imageUri = image,
        structuredMode = current.structuredMode,
        studentClass = current.selectedClass,
        subject = current.selectedSubject,
        replyToSnippet = current.replyToAnswerSnippet,
        preferredProvider = preferred,
        onTryingProvider = { provider ->
          localState.update { it.copy(activeTryingProvider = provider) }
        },
      )

      result.fold(
        onSuccess = {
          feedbackManager.playAnswerReadyFeedback()
          localState.update {
            it.copy(
              isAsking = false,
              activeTryingProvider = null,
              promptText = "",
              selectedImageUri = null,
              replyToAnswerSnippet = null,
              askError = null,
            )
          }
        },
        onFailure = { err ->
          localState.update {
            it.copy(
              isAsking = false,
              activeTryingProvider = null,
              askError = err.message ?: "Unable to get an answer right now.",
            )
          }
        },
      )
    }
  }

  fun rewriteAnswer(answerId: Long, mode: AnswerRewriteMode) {
    if (localState.value.rewritingAnswerId != null) return
    feedbackManager.playTapFeedback()
    val preferred = localState.value.enginePreference.providerId
    viewModelScope.launch {
      localState.update { it.copy(rewritingAnswerId = answerId, askError = null) }
      val result = answerRepo.rewriteAnswer(
        answerId = answerId,
        mode = mode,
        preferredProvider = preferred,
        onTryingProvider = { provider ->
          localState.update { it.copy(activeTryingProvider = provider) }
        },
      )
      result.fold(
        onSuccess = {
          feedbackManager.playAnswerReadyFeedback()
          localState.update { it.copy(rewritingAnswerId = null, activeTryingProvider = null) }
        },
        onFailure = { err ->
          localState.update {
            it.copy(
              rewritingAnswerId = null,
              activeTryingProvider = null,
              askError = err.message ?: "Could not resize answer.",
            )
          }
        },
      )
    }
  }

  fun toggleBookmark(id: Long) {
    feedbackManager.playTapFeedback()
    viewModelScope.launch { answerRepo.toggleBookmark(id) }
  }

  fun deleteAnswer(id: Long) {
    viewModelScope.launch { answerRepo.deleteAnswer(id) }
  }

  fun clearCooldowns() {
    viewModelScope.launch { aiRouter.clearCooldowns() }
  }

  fun updateSearchQuery(query: String) {
    localState.update { it.copy(searchQuery = query) }
  }

  fun selectFilter(filter: LibraryFilter) {
    localState.update { it.copy(selectedFilter = filter) }
  }

  // Friends & Chat Actions
  fun updateFriendSearch(query: String) {
    localState.update { it.copy(friendSearchQuery = query) }
    cloudSearchJob?.cancel()
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
      localState.update { it.copy(cloudDiscoverResults = emptyList()) }
      return
    }
    cloudSearchJob = viewModelScope.launch {
      delay(200L)
      val results = friendRepo.searchCloudProfiles(trimmed)
      localState.update { it.copy(cloudDiscoverResults = results) }
    }
  }

  fun addFriend(
    name: String,
    handleOrEmail: String = "",
    studentClass: String = localState.value.selectedClass,
    subject: String = localState.value.selectedSubject,
    avatarUri: Uri? = null,
  ) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) return
    viewModelScope.launch {
      val id = friendRepo.addFriend(cleanName, handleOrEmail, studentClass, subject, avatarUri)
      localState.update { it.copy(friendSearchQuery = "", cloudDiscoverResults = emptyList()) }
      activeChatFriendId.value = id
    }
  }

  fun promoteToFriend(person: FriendEntity) {
    viewModelScope.launch {
      friendRepo.promoteToFriend(person)
    }
  }

  fun deleteFriend(friendId: Long) {
    viewModelScope.launch {
      if (activeChatFriendId.value == friendId) {
        activeChatFriendId.value = null
      }
      friendRepo.deleteFriend(friendId)
    }
  }

  fun openFriendChat(friendId: Long?) {
    activeChatFriendId.value = friendId
    localState.update {
      it.copy(
        chatMessageDraft = "",
        chatImageUri = null,
        replyToChatMessage = null,
      )
    }
  }

  fun updateChatDraft(text: String) {
    localState.update { it.copy(chatMessageDraft = text) }
  }

  fun setChatImage(uri: Uri?) {
    localState.update { it.copy(chatImageUri = uri) }
  }

  fun setReplyToChatMessage(message: ChatMessageEntity?) {
    localState.update { it.copy(replyToChatMessage = message) }
  }

  fun sendChatMessage() {
    val friendId = activeChatFriendId.value ?: return
    val current = localState.value
    val text = current.chatMessageDraft.trim()
    val image = current.chatImageUri
    if (text.isEmpty() && image == null) return

    val replyTarget = current.replyToChatMessage
    val replyPreview = replyTarget?.let {
      val prefix = if (it.senderIsMe) "You" else uiState.value.activeChatFriend?.name ?: "Friend"
      val snippet = it.text.ifBlank { "Photo" }.take(80)
      "$prefix: $snippet"
    }

    viewModelScope.launch {
      friendRepo.sendMessage(
        friendId = friendId,
        text = text,
        imageUri = image,
        replyToMessageId = replyTarget?.id,
        replyToPreview = replyPreview,
      )
      feedbackManager.playMessageFeedback()
      localState.update {
        it.copy(
          chatMessageDraft = "",
          chatImageUri = null,
          replyToChatMessage = null,
        )
      }
    }
  }

  fun deleteChatMessage(messageId: Long) {
    viewModelScope.launch { friendRepo.deleteMessage(messageId) }
  }
}

private data class FiveTuple<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)
