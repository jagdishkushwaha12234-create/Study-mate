package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudyNote
import com.example.data.model.UserProfile
import com.example.ui.components.GamificationHeader
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    recentNotes: List<StudyNote>,
    onOpenTutor: (subject: String, topic: String) -> Unit,
    onOpenPractice: (subject: String, topic: String) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenBoard: (isWhiteboard: Boolean) -> Unit,
    onOpenImageScan: () -> Unit,
    onOpenVoiceTutor: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenRewards: () -> Unit
) {
    var showQuickStudySheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            GamificationHeader(
                xp = profile.xp,
                streak = profile.streak,
                avatarEmoji = "🦉",
                onAvatarClick = onOpenProfile,
                onStreakClick = onOpenRewards,
                onXpClick = onOpenRewards
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showQuickStudySheet = true },
                containerColor = IndigoPrimary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("+ Study", fontWeight = FontWeight.Bold) },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("fab_quick_study")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            // Student Welcome & Class Banner
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Hello, ${profile.name.split(" ").firstOrNull() ?: "Student"}! 👋",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${profile.grade} • ${profile.curriculum}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = IndigoPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "• Goal: ${profile.learningGoal}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenReminders,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(IndigoContainer)
                            .testTag("home_reminders_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Reminders",
                            tint = IndigoPrimary
                        )
                    }
                }
            }

            // Hero "Continue Learning" Card
            item {
                val currentSubject = recentNotes.firstOrNull()?.subject ?: "Science"
                val currentTopic = recentNotes.firstOrNull()?.topic ?: "Force and Pressure"

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("continue_learning_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF4F46E5),
                                        Color(0xFF4338CA),
                                        Color(0xFF3730A3)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = currentSubject.uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = "65% Completed",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AmberStarLight
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = currentTopic,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Text(
                                text = "Continue learning concepts, formulas & review questions",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            LinearProgressIndicator(
                                progress = { 0.65f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = AmberStar,
                                trackColor = Color.White.copy(alpha = 0.25f)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onOpenTutor(currentSubject, currentTopic) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("continue_tutor_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberStar)
                                ) {
                                    Text(
                                        text = "Continue Learning",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF451A03),
                                        fontSize = 14.sp
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { onOpenPractice(currentSubject, currentTopic) },
                                    modifier = Modifier.height(44.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.2f),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Practice", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Tool Shortcuts Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        modifier = Modifier.weight(1f),
                        emoji = "🎤",
                        title = "Voice Tutor",
                        badge = "Live",
                        containerColor = AccentCyanContainer,
                        onClick = onOpenVoiceTutor
                    )
                    QuickActionTile(
                        modifier = Modifier.weight(1f),
                        emoji = "📸",
                        title = "Snap Notes",
                        badge = "AI Scan",
                        containerColor = SoftPurpleContainer,
                        onClick = onOpenImageScan
                    )
                    QuickActionTile(
                        modifier = Modifier.weight(1f),
                        emoji = "📐",
                        title = "Blackboard",
                        badge = "Solver",
                        containerColor = Color(0xFFDCFCE7),
                        onClick = { onOpenBoard(false) }
                    )
                }
            }

            // Today's Missions Card (Duolingo Style Checklist)
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SectionHeader(title = "Today's Mission", subtitle = "Complete missions to earn +50 XP bonus")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        MissionItem(
                            icon = "✍️",
                            title = "Solve 5 practice questions",
                            progressText = "3 / 5",
                            progress = 0.6f,
                            isDone = false,
                            onClick = { onOpenPractice("Science", "Force and Pressure") }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = BorderLight)
                        MissionItem(
                            icon = "🧠",
                            title = "Review 10 flashcards",
                            progressText = "10 / 10",
                            progress = 1.0f,
                            isDone = true,
                            onClick = onOpenFlashcards
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = BorderLight)
                        MissionItem(
                            icon = "📖",
                            title = "Read study notes",
                            progressText = "1 / 1",
                            progress = 1.0f,
                            isDone = true,
                            onClick = {}
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = BorderLight)
                        MissionItem(
                            icon = "🤖",
                            title = "Complete 1 AI tutor session",
                            progressText = "0 / 1",
                            progress = 0.0f,
                            isDone = false,
                            onClick = { onOpenTutor("Science", "Force and Pressure") }
                        )
                    }
                }
            }

            // Continue From Last Session
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SectionHeader(title = "Continue From Last Session")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = IndigoContainer.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("⏱️ Yesterday you studied:", fontSize = 13.sp, color = IndigoPrimary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Mathematics • Fractions & Decimals",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnIndigoContainer
                        )
                        Text(
                            text = "You learned dividing fractions and simplifying reciprocal values.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { onOpenPractice("Mathematics", "Fractions") },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Practice", fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = onOpenFlashcards,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Flashcards", fontSize = 13.sp)
                            }

                            TextButton(
                                onClick = { onOpenTutor("Mathematics", "Fractions") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Ask Tutor", fontSize = 13.sp, color = IndigoPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Recommended For You
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SectionHeader(
                    title = "Recommended For You",
                    subtitle = "AI personalized for ${profile.grade} curriculum"
                )

                val recommendations = listOf(
                    Triple("🔬 Science", "Photosynthesis & Plant Food", "Concept & Diagram"),
                    Triple("📐 Math", "Linear Equations in One Variable", "Step-by-step solving"),
                    Triple("🌍 Social", "Resources & Development", "Key definitions & map"),
                    Triple("📖 English", "Active and Passive Voice", "Rules & 10 exercises")
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recommendations) { (subjectTag, title, desc) ->
                        Card(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onOpenTutor(subjectTag.substringAfter(" "), title) }
                                .testTag("recommended_card_$title"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = subjectTag,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = desc,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Start Lesson", fontSize = 12.sp, color = IndigoPrimary, fontWeight = FontWeight.Bold)
                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        tint = IndigoPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet for Quick Study Options
    if (showQuickStudySheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickStudySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Study Options",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose how you'd like to learn right now",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                StudyOptionRow("🤖", "Ask AI Tutor", "Chat, ask doubts, get step-by-step hints") {
                    showQuickStudySheet = false
                    onOpenTutor("Science", "General")
                }
                StudyOptionRow("🎤", "Voice Learning", "Hands-free voice tutor conversation") {
                    showQuickStudySheet = false
                    onOpenVoiceTutor()
                }
                StudyOptionRow("📸", "Upload Image / Notes", "Convert textbook pages or homework to notes") {
                    showQuickStudySheet = false
                    onOpenImageScan()
                }
                StudyOptionRow("📐", "Interactive Blackboard", "Chalkboard drawing with step-by-step AI solver") {
                    showQuickStudySheet = false
                    onOpenBoard(false)
                }
                StudyOptionRow("📝", "Whiteboard Canvas", "Clean white canvas for sketching and formulas") {
                    showQuickStudySheet = false
                    onOpenBoard(true)
                }
                StudyOptionRow("🎯", "Smart Practice", "Practice non-repeating questions on your weak areas") {
                    showQuickStudySheet = false
                    onOpenPractice("Mathematics", "Fractions")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun QuickActionTile(
    modifier: Modifier,
    emoji: String,
    title: String,
    badge: String,
    containerColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("quick_action_$title"),
        color = containerColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(emoji, fontSize = 22.sp)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color(0xFF0F172A)
            )
        }
    }
}

@Composable
fun MissionItem(
    icon: String,
    title: String,
    progressText: String,
    progress: Float,
    isDone: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (isDone) XpGreenContainer else IndigoContainer),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = XpGreen, modifier = Modifier.size(20.dp))
            } else {
                Text(icon, fontSize = 18.sp)
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                fontSize = 14.sp,
                color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (isDone) XpGreen else IndigoPrimary,
                trackColor = BorderLight
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = progressText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDone) XpGreen else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun StudyOptionRow(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 24.sp)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
