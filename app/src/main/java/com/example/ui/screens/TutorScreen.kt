package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudyNote
import com.example.data.model.TutorMessage
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TutorScreen(
    profile: UserProfile,
    messages: List<TutorMessage>,
    initialSubject: String = "Science",
    initialTopic: String = "General",
    onSendMessage: suspend (text: String, enableHighThinking: Boolean) -> Result<String>,
    onGenerateNotesFromSession: suspend (content: String) -> Result<StudyNote>,
    onClearChat: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    isSpeaking: Boolean,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    isListeningVoice: Boolean,
    onOpenPractice: (subject: String, topic: String) -> Unit,
    onOpenFlashcards: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var selectedLanguageMode by remember { mutableStateOf(profile.aiExplanationLevel) } // Simple, Normal, Detailed
    var enableHighThinking by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var showAfterSessionDialog by remember { mutableStateOf(false) }
    var sessionGeneratedNote by remember { mutableStateOf<StudyNote?>(null) }
    var isGeneratingNotes by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val suggestedQuestions = listOf(
        "What is friction?",
        "Explain photosynthesis simply",
        "Help me solve 2x + 5 = 15",
        "Why is 3/4 bigger than 1/2?",
        "Difference between speed & velocity"
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tutor Header Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(IndigoContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🦉", fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "StudyMate AI Tutor",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "${profile.grade} • ${if (enableHighThinking) "🧠 High Thinking" else "⚡ Fast"}",
                                    fontSize = 11.sp,
                                    color = if (enableHighThinking) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (enableHighThinking) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Thinking Mode Toggle
                            FilterChip(
                                selected = enableHighThinking,
                                onClick = { enableHighThinking = !enableHighThinking },
                                label = { Text(if (enableHighThinking) "High Thinking" else "Deep Reason", fontSize = 11.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Psychology,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("tutor_thinking_toggle")
                            )

                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier.testTag("clear_chat_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Clear Chat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Easy Language Mode Selector: Simple / Normal / Detailed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Explanation Mode:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Simple", "Normal", "Detailed").forEach { mode ->
                                val isSelected = selectedLanguageMode == mode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) IndigoPrimary else IndigoContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedLanguageMode = mode }
                                        .testTag("mode_$mode")
                                ) {
                                    Text(
                                        text = mode,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else IndigoPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Generate Notes Button
                        if (messages.size >= 2) {
                            FilledTonalButton(
                                onClick = {
                                    coroutineScope.launch {
                                        isGeneratingNotes = true
                                        val fullText = messages.joinToString("\n") { "${it.role}: ${it.content}" }
                                        val result = onGenerateNotesFromSession(fullText)
                                        result.onSuccess { note ->
                                            sessionGeneratedNote = note
                                            showAfterSessionDialog = true
                                        }
                                        isGeneratingNotes = false
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("generate_session_notes_button")
                            ) {
                                if (isGeneratingNotes) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("📝 Notes", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Chat Messages Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(IndigoContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🎓", fontSize = 36.sp)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Ask anything! I'm your patient tutor.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "I'll guide you step-by-step with hints, examples, and simple analogies.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }

                items(messages) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = { onSpeakText(msg.content) },
                        onStopSpeak = onStopSpeaking,
                        isSpeaking = isSpeaking
                    )
                }

                if (isSending) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = IndigoPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (enableHighThinking) "Thinking deeply step-by-step..." else "StudyMate is typing...",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Quick Prompt Pills
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(suggestedQuestions) { prompt ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .clickable {
                                inputText = prompt
                            }
                            .testTag("prompt_pill_$prompt")
                    ) {
                        Text(
                            text = prompt,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Bottom Input Bar with Voice Support
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Voice Input Button (Speech-to-text)
                    IconButton(
                        onClick = {
                            onStartVoiceInput { transcribed ->
                                inputText = transcribed
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isListeningVoice) Color(0xFFFEE2E2) else IndigoContainer)
                            .testTag("tutor_voice_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice input",
                            tint = if (isListeningVoice) Color(0xFFDC2626) else IndigoPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Ask your doubt or problem...", fontSize = 14.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tutor_input_field"),
                        shape = RoundedCornerShape(20.dp),
                        maxLines = 4
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            val textToSend = inputText.trim()
                            if (textToSend.isNotEmpty()) {
                                inputText = ""
                                isSending = true
                                coroutineScope.launch {
                                    val prefix = when (selectedLanguageMode) {
                                        "Simple" -> "[Explain in simple, everyday language with an easy analogy] "
                                        "Detailed" -> "[Provide detailed step-by-step explanation with in-depth context] "
                                        else -> ""
                                    }
                                    onSendMessage(prefix + textToSend, enableHighThinking)
                                    isSending = false
                                }
                            }
                        },
                        enabled = inputText.isNotBlank() && !isSending,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (inputText.isNotBlank()) IndigoPrimary else Color(0xFFCBD5E1))
                            .testTag("tutor_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    // After Session Experience Dialog
    if (showAfterSessionDialog && sessionGeneratedNote != null) {
        val note = sessionGeneratedNote!!
        AlertDialog(
            onDismissRequest = { showAfterSessionDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🎉", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Great work! Session Saved", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Topic: ${note.title}",
                        fontWeight = FontWeight.Bold,
                        color = IndigoPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Your AI study partner summarized the key points and saved flashcards to your library.")
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = note.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAfterSessionDialog = false
                        onOpenPractice(note.subject, note.topic)
                    }
                ) {
                    Text("Practice Questions ✍️")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAfterSessionDialog = false
                        onOpenFlashcards()
                    }
                ) {
                    Text("Review Flashcards")
                }
            }
        )
    }
}

@Composable
fun ChatBubble(
    message: TutorMessage,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    isSpeaking: Boolean
) {
    val isUser = message.role == "user"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(IndigoContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("🦉", fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) IndigoPrimary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, BorderLight),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!isUser && message.thinkingSummary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IndigoContainer.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "🧠 " + message.thinkingSummary,
                            fontSize = 11.sp,
                            color = IndigoPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = message.content,
                    fontSize = 14.sp,
                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )

                if (!isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isSpeaking) onStopSpeak() else onSpeak()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                contentDescription = "Listen to answer",
                                tint = IndigoPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
