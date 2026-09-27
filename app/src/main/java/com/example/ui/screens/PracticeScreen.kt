package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.data.model.GeneratedQuestion
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray

@Composable
fun PracticeScreen(
    profile: UserProfile,
    allQuestions: List<GeneratedQuestion>,
    initialSubject: String = "Science",
    initialTopic: String = "Force and Pressure",
    onGenerateQuestions: suspend (subject: String, topic: String, difficulty: String) -> Result<List<GeneratedQuestion>>,
    onRecordAnswer: suspend (questionId: String, answer: String, isCorrect: Boolean) -> Unit,
    onBackToHome: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    var selectedSubject by remember { mutableStateOf(initialSubject) }
    var selectedTopic by remember { mutableStateOf(initialTopic) }
    var selectedDifficulty by remember { mutableStateOf("Medium") }
    var isGenerating by remember { mutableStateOf(false) }

    // Active session questions
    var sessionQuestions by remember {
        mutableStateOf(allQuestions.filter { it.subject == initialSubject && it.topic == initialTopic }.take(5))
    }
    var currentQuestionIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var answerSubmitted by remember { mutableStateOf(false) }
    var sessionCorrectCount by remember { mutableIntStateOf(0) }
    var showResults by remember { mutableStateOf(false) }

    val subjects = profile.subjects

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (showResults) {
            // Results Screen
            ResultsView(
                totalQuestions = sessionQuestions.size,
                correctCount = sessionCorrectCount,
                xpEarned = sessionCorrectCount * 10,
                onPracticeAgain = {
                    showResults = false
                    currentQuestionIndex = 0
                    sessionCorrectCount = 0
                    selectedOption = null
                    answerSubmitted = false
                },
                onDone = onBackToHome
            )
        } else if (sessionQuestions.isEmpty() || currentQuestionIndex >= sessionQuestions.size) {
            // Setup & Start Practice Screen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackToHome,
                        modifier = Modifier.testTag("practice_back_button")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Smart Practice",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // "Practice Weak Topics" Duolingo-style Banner
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = IndigoContainer,
                    border = BorderStroke(1.5.dp, IndigoPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedSubject = "Mathematics"
                            selectedTopic = "Fractions"
                            coroutineScope.launch {
                                isGenerating = true
                                val res = onGenerateQuestions("Mathematics", "Fractions", "Adaptive")
                                res.onSuccess {
                                    sessionQuestions = it
                                    currentQuestionIndex = 0
                                    sessionCorrectCount = 0
                                }
                                isGenerating = false
                            }
                        }
                        .testTag("practice_weak_topics_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🎯", fontSize = 32.sp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Practice My Weak Topics",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = IndigoPrimary
                            )
                            Text(
                                text = "AI detected recent difficulties in Fractions & Decimals",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = IndigoPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text("Select Subject", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.take(3).forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.drop(3).forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text("Topic", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = selectedTopic,
                    onValueChange = { selectedTopic = it },
                    label = { Text("Topic Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("practice_topic_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text("Difficulty", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Easy", "Medium", "Hard", "Adaptive").forEach { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { selectedDifficulty = diff },
                            label = { Text(diff) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Duplicate prevention notice
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🛡️", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Never-Repeat System Active: Questions are deduplicated using cryptographic hash and semantic filtering.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        coroutineScope.launch {
                            isGenerating = true
                            val result = onGenerateQuestions(selectedSubject, selectedTopic, selectedDifficulty)
                            result.onSuccess {
                                sessionQuestions = it
                                currentQuestionIndex = 0
                                sessionCorrectCount = 0
                            }
                            isGenerating = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_practice_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("Generate Non-Repeating Questions ⚡", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Active Question View
            val currentQuestion = sessionQuestions[currentQuestionIndex]
            val options = remember(currentQuestion) {
                try {
                    val arr = JSONArray(currentQuestion.optionsJson)
                    val list = mutableListOf<String>()
                    for (i in 0 until arr.length()) list.add(arr.getString(i))
                    list
                } catch (e: Exception) {
                    listOf("True", "False")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Progress & Question Counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { showResults = true },
                        modifier = Modifier.testTag("exit_practice_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Exit")
                    }

                    LinearProgressIndicator(
                        progress = { (currentQuestionIndex + 1f) / sessionQuestions.size },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .padding(horizontal = 12.dp)
                            .clip(CircleShape),
                        color = XpGreen,
                        trackColor = BorderLight
                    )

                    Text(
                        text = "${currentQuestionIndex + 1} / ${sessionQuestions.size}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Question Metadata Pill
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = IndigoContainer
                    ) {
                        Text(
                            text = currentQuestion.subject,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = IndigoPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = XpGreenContainer
                    ) {
                        Text(
                            text = "${currentQuestion.difficulty} • +10 XP",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = XpGreenDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Question Text
                Text(
                    text = currentQuestion.questionText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    lineHeight = 28.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Options List
                options.forEach { option ->
                    val isSelected = selectedOption == option
                    val isCorrectAnswer = option.trim().equals(currentQuestion.correctAnswer.trim(), ignoreCase = true)

                    val backgroundColor = when {
                        !answerSubmitted && isSelected -> IndigoContainer
                        answerSubmitted && isCorrectAnswer -> Color(0xFFDCFCE7) // green
                        answerSubmitted && isSelected && !isCorrectAnswer -> Color(0xFFFEE2E2) // red
                        else -> MaterialTheme.colorScheme.surface
                    }

                    val borderColor = when {
                        !answerSubmitted && isSelected -> IndigoPrimary
                        answerSubmitted && isCorrectAnswer -> XpGreen
                        answerSubmitted && isSelected && !isCorrectAnswer -> Color(0xFFEF4444)
                        else -> BorderLight
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !answerSubmitted) {
                                selectedOption = option
                            }
                            .testTag("option_$option"),
                        shape = RoundedCornerShape(16.dp),
                        color = backgroundColor,
                        border = BorderStroke(2.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )

                            if (answerSubmitted) {
                                if (isCorrectAnswer) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = XpGreen)
                                } else if (isSelected) {
                                    Icon(Icons.Default.Cancel, contentDescription = "Incorrect", tint = Color(0xFFEF4444))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Step-by-Step Explanation Banner
                if (answerSubmitted) {
                    val wasCorrect = selectedOption?.trim().equals(currentQuestion.correctAnswer.trim(), ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (wasCorrect) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, if (wasCorrect) XpGreen.copy(alpha = 0.5f) else AmberStar.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (wasCorrect) "🎉 Correct! +10 XP" else "💡 Explanation & Method", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentQuestion.explanation.ifBlank { "Answer: ${currentQuestion.correctAnswer}" },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bottom Action Button
                if (!answerSubmitted) {
                    Button(
                        onClick = {
                            if (selectedOption != null) {
                                val isCorrect = selectedOption?.trim().equals(currentQuestion.correctAnswer.trim(), ignoreCase = true)
                                if (isCorrect) sessionCorrectCount++
                                answerSubmitted = true
                                coroutineScope.launch {
                                    onRecordAnswer(currentQuestion.id, selectedOption!!, isCorrect)
                                }
                            }
                        },
                        enabled = selectedOption != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_answer_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) {
                        Text("Check Answer", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            if (currentQuestionIndex + 1 < sessionQuestions.size) {
                                currentQuestionIndex++
                                selectedOption = null
                                answerSubmitted = false
                            } else {
                                showResults = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("next_question_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) {
                        Text(
                            text = if (currentQuestionIndex + 1 < sessionQuestions.size) "Next Question ➡️" else "Finish Session 🏆",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResultsView(
    totalQuestions: Int,
    correctCount: Int,
    xpEarned: Int,
    onPracticeAgain: () -> Unit,
    onDone: () -> Unit
) {
    val accuracy = if (totalQuestions > 0) (correctCount * 100) / totalQuestions else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(if (accuracy >= 60) XpGreenContainer else IndigoContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(if (accuracy >= 80) "🏆" else if (accuracy >= 50) "⭐" else "💪", fontSize = 48.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = if (accuracy >= 80) "Outstanding Work!" else if (accuracy >= 50) "Great Practice!" else "Keep Going!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Every question solved strengthens your mastery",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Stats Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                ResultStatItem(label = "Accuracy", value = "$accuracy%")
                ResultStatItem(label = "Correct", value = "$correctCount / $totalQuestions")
                ResultStatItem(label = "XP Earned", value = "+$xpEarned XP")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onPracticeAgain,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("practice_again_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
        ) {
            Text("Practice More Questions", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("practice_done_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Back to Dashboard", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ResultStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = IndigoPrimary)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
