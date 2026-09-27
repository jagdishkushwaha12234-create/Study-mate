package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BoardDrawing
import com.example.data.model.RewardItem
import com.example.data.model.StudyNote
import com.example.data.model.UserProfile
import com.example.data.repository.StudyRepository
import com.example.ui.components.AppBottomNav
import com.example.ui.screens.*
import com.example.ui.theme.StudyMateTheme
import com.example.util.VoiceManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var repository: StudyRepository
    private lateinit var voiceManager: VoiceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        repository = StudyRepository(this)
        voiceManager = VoiceManager(this)

        setContent {
            StudyMateTheme {
                StudyMateApp(repository, voiceManager)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceManager.shutdown()
    }
}

@Composable
fun StudyMateApp(
    repository: StudyRepository,
    voiceManager: VoiceManager
) {
    val coroutineScope = rememberCoroutineScope()

    val userProfile by repository.userProfile.collectAsStateWithLifecycle()
    val notes by repository.notes.collectAsStateWithLifecycle(initialValue = emptyList())
    val flashcards by repository.flashcards.collectAsStateWithLifecycle(initialValue = emptyList())
    val questions by repository.questions.collectAsStateWithLifecycle(initialValue = emptyList())
    val tutorMessages by repository.tutorMessages.collectAsStateWithLifecycle(initialValue = emptyList())
    val boardDrawings by repository.boardDrawings.collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by repository.reminders.collectAsStateWithLifecycle(initialValue = emptyList())

    val isSpeaking by voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val isListening by voiceManager.isListening.collectAsStateWithLifecycle()

    // Navigation state
    // Top-level flow: "welcome", "signin", "signup", "onboarding", "main"
    var authState by remember { mutableStateOf("main") } // default to main for instant exploration, user can sign in/out
    var currentBottomRoute by remember { mutableStateOf("home") } // home, tutor, practice, board, library, profile
    var subScreen by remember { mutableStateOf<String?>(null) } // "notes", "flashcards", "rewards", "progress", "reminders", "premium"

    // Contextual params for transitions
    var tutorInitialSubject by remember { mutableStateOf("Science") }
    var tutorInitialTopic by remember { mutableStateOf("Force and Pressure") }
    var practiceInitialSubject by remember { mutableStateOf("Science") }
    var practiceInitialTopic by remember { mutableStateOf("Force and Pressure") }
    var isWhiteboardMode by remember { mutableStateOf(false) }

    // Audio permission launcher
    var pendingVoiceCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pendingVoiceCallback?.let { cb ->
                voiceManager.startListening(
                    onResult = { text -> cb(text) }
                )
            }
        }
    }

    fun requestVoiceInput(callback: (String) -> Unit) {
        pendingVoiceCallback = callback
        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    // Top-Level Navigation Controller
    when (authState) {
        "welcome" -> {
            WelcomeScreen(
                onGetStarted = { authState = "onboarding" },
                onSignIn = { authState = "signin" }
            )
        }

        "signin" -> {
            BackHandler { authState = "welcome" }
            SignInScreen(
                onSignInWithFirebase = { email, pass ->
                    val res = com.example.data.remote.FirebaseStudySync.signInWithEmail(email, pass)
                    res.onSuccess { uid ->
                        val existing = repository.userProfile.value
                        repository.updateUserProfile(existing.copy(uid = uid, email = email))
                    }
                    res
                },
                onSendResetEmail = { email ->
                    com.example.data.remote.FirebaseStudySync.sendPasswordReset(email)
                },
                onSignInSuccess = { authState = "main" },
                onNavigateToSignUp = { authState = "signup" },
                onContinueAsGuest = { authState = "main" }
            )
        }

        "signup" -> {
            BackHandler { authState = "signin" }
            SignUpScreen(
                onSignUpWithFirebase = { name, email, pass ->
                    val res = com.example.data.remote.FirebaseStudySync.signUpWithEmail(name, email, pass)
                    res.onSuccess { uid ->
                        val existing = repository.userProfile.value
                        repository.updateUserProfile(existing.copy(uid = uid, name = name, email = email))
                    }
                    res
                },
                onSignUpSuccess = { authState = "onboarding" },
                onNavigateToSignIn = { authState = "signin" }
            )
        }

        "onboarding" -> {
            BackHandler { authState = "welcome" }
            OnboardingScreen(
                initialProfile = userProfile,
                onCompleteOnboarding = { updated ->
                    repository.updateUserProfile(updated)
                    authState = "main"
                }
            )
        }

        "main" -> {
            // Handle Back key properly
            BackHandler(enabled = subScreen != null || currentBottomRoute != "home") {
                if (subScreen != null) {
                    subScreen = null
                } else if (currentBottomRoute != "home") {
                    currentBottomRoute = "home"
                }
            }

            Scaffold(
                bottomBar = {
                    if (subScreen == null) {
                        AppBottomNav(
                            currentRoute = currentBottomRoute,
                            onNavigate = { route ->
                                currentBottomRoute = route
                                subScreen = null
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Sub Screens
                    if (subScreen != null) {
                        when (subScreen) {
                            "notes" -> {
                                NotesScreen(
                                    notes = notes,
                                    onAnalyzeImageToNotes = { bitmap, prompt ->
                                        repository.analyzeImageToNotes(bitmap, prompt)
                                    },
                                    onGenerateFromText = { title, text, subj, top ->
                                        repository.generateNotesFromContent(title, text, subj, top, "Document Scan")
                                    },
                                    onBack = { subScreen = null }
                                )
                            }

                            "flashcards" -> {
                                FlashcardsScreen(
                                    flashcards = flashcards,
                                    onGenerateFlashcards = { subj, top ->
                                        repository.generateFlashcards(subj, top)
                                    },
                                    onUpdateMastery = { cardId, known ->
                                        repository.updateFlashcardMastery(cardId, known)
                                    },
                                    onBack = { subScreen = null }
                                )
                            }

                            "rewards" -> {
                                RewardsScreen(
                                    profile = userProfile,
                                    onRedeemReward = { reward ->
                                        repository.addXp(-reward.costXp, "Redeemed ${reward.title}")
                                    },
                                    onBack = { subScreen = null }
                                )
                            }

                            "progress" -> {
                                ProgressScreen(
                                    profile = userProfile,
                                    totalNotesCount = notes.size,
                                    totalFlashcardsCount = flashcards.size,
                                    totalQuestionsCount = questions.size,
                                    onBack = { subScreen = null }
                                )
                            }

                            "reminders" -> {
                                RemindersScreen(
                                    reminders = reminders,
                                    onAddReminder = { rem ->
                                        repository.addReminder(rem)
                                    },
                                    onDeleteReminder = { id ->
                                        repository.deleteReminder(id)
                                    },
                                    onBack = { subScreen = null }
                                )
                            }

                            "premium" -> {
                                PremiumScreen(
                                    isPremium = userProfile.isPremium,
                                    onUpgrade = {
                                        repository.updateUserProfile(userProfile.copy(isPremium = true))
                                    },
                                    onBack = { subScreen = null }
                                )
                            }
                        }
                    } else {
                        // Main Bottom Nav Screens
                        when (currentBottomRoute) {
                            "home" -> {
                                HomeScreen(
                                    profile = userProfile,
                                    recentNotes = notes,
                                    onOpenTutor = { subj, topic ->
                                        tutorInitialSubject = subj
                                        tutorInitialTopic = topic
                                        currentBottomRoute = "tutor"
                                    },
                                    onOpenPractice = { subj, topic ->
                                        practiceInitialSubject = subj
                                        practiceInitialTopic = topic
                                        currentBottomRoute = "practice"
                                    },
                                    onOpenFlashcards = { subScreen = "flashcards" },
                                    onOpenBoard = { isWhiteboard ->
                                        isWhiteboardMode = isWhiteboard
                                        currentBottomRoute = "board"
                                    },
                                    onOpenImageScan = { subScreen = "notes" },
                                    onOpenVoiceTutor = { currentBottomRoute = "tutor" },
                                    onOpenReminders = { subScreen = "reminders" },
                                    onOpenProfile = { currentBottomRoute = "profile" },
                                    onOpenRewards = { subScreen = "rewards" }
                                )
                            }

                            "tutor" -> {
                                TutorScreen(
                                    profile = userProfile,
                                    messages = tutorMessages,
                                    initialSubject = tutorInitialSubject,
                                    initialTopic = tutorInitialTopic,
                                    onSendMessage = { text, enableThinking ->
                                        repository.sendTutorMessage(
                                            text = text,
                                            subject = tutorInitialSubject,
                                            topic = tutorInitialTopic,
                                            enableHighThinking = enableThinking
                                        )
                                    },
                                    onGenerateNotesFromSession = { content ->
                                        repository.generateNotesFromContent(
                                            sourceTitle = "$tutorInitialTopic Notes",
                                            content = content,
                                            subject = tutorInitialSubject,
                                            topic = tutorInitialTopic
                                        )
                                    },
                                    onClearChat = {
                                        coroutineScope.launch {
                                            repository.clearTutorChat()
                                        }
                                    },
                                    onSpeakText = { text ->
                                        voiceManager.speak(text)
                                    },
                                    onStopSpeaking = {
                                        voiceManager.stopSpeaking()
                                    },
                                    isSpeaking = isSpeaking,
                                    onStartVoiceInput = { callback ->
                                        requestVoiceInput(callback)
                                    },
                                    isListeningVoice = isListening,
                                    onOpenPractice = { subj, top ->
                                        practiceInitialSubject = subj
                                        practiceInitialTopic = top
                                        currentBottomRoute = "practice"
                                    },
                                    onOpenFlashcards = { subScreen = "flashcards" }
                                )
                            }

                            "practice" -> {
                                PracticeScreen(
                                    profile = userProfile,
                                    allQuestions = questions,
                                    initialSubject = practiceInitialSubject,
                                    initialTopic = practiceInitialTopic,
                                    onGenerateQuestions = { subj, topic, diff ->
                                        repository.generateNeverRepeatQuestions(subj, topic, diff)
                                    },
                                    onRecordAnswer = { qId, ans, isCorrect ->
                                        repository.recordQuestionAnswer(qId, ans, isCorrect)
                                    },
                                    onBackToHome = { currentBottomRoute = "home" }
                                )
                            }

                            "board" -> {
                                BoardScreen(
                                    initialIsWhiteboard = isWhiteboardMode,
                                    onSolveBoardWithAi = { title, working, type, bitmap ->
                                        repository.solveOrExplainBoard(title, working, type, bitmap)
                                    },
                                    onSaveBoard = { drawing ->
                                        repository.saveBoardDrawing(drawing)
                                    },
                                    onBack = { currentBottomRoute = "home" }
                                )
                            }

                            "library" -> {
                                LibraryScreen(
                                    notes = notes,
                                    flashcards = flashcards,
                                    questions = questions,
                                    boards = boardDrawings,
                                    onOpenNote = { subScreen = "notes" },
                                    onOpenFlashcards = { subScreen = "flashcards" },
                                    onOpenPractice = { currentBottomRoute = "practice" },
                                    onOpenBoard = { currentBottomRoute = "board" }
                                )
                            }

                            "profile" -> {
                                ProfileScreen(
                                    profile = userProfile,
                                    onUpdateProfile = { updated ->
                                        repository.updateUserProfile(updated)
                                    },
                                    onWipeStudyHistory = {
                                        repository.wipeUserStudyHistory()
                                    },
                                    onOpenPremium = { subScreen = "premium" },
                                    onSignOut = { authState = "welcome" },
                                    onBack = { currentBottomRoute = "home" }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
