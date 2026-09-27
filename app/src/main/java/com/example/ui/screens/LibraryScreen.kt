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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BoardDrawing
import com.example.data.model.Flashcard
import com.example.data.model.GeneratedQuestion
import com.example.data.model.StudyNote
import com.example.ui.theme.*

@Composable
fun LibraryScreen(
    notes: List<StudyNote>,
    flashcards: List<Flashcard>,
    questions: List<GeneratedQuestion>,
    boards: List<BoardDrawing>,
    onOpenNote: (StudyNote) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenPractice: () -> Unit,
    onOpenBoard: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") } // All, Notes, Flashcards, Questions, Boards
    var selectedSubjectFilter by remember { mutableStateOf("All") }

    val categories = listOf("All", "Notes 📝", "Flashcards 🧠", "Questions ✍️", "Boards 📐")
    val subjects = listOf("All", "Science", "Mathematics", "English", "Social Science")

    // Filter notes
    val filteredNotes = remember(notes, searchQuery, selectedSubjectFilter, selectedCategory) {
        if (selectedCategory != "All" && !selectedCategory.startsWith("Notes")) emptyList()
        else notes.filter {
            (selectedSubjectFilter == "All" || it.subject.equals(selectedSubjectFilter, true)) &&
            (searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.simpleExplanation.contains(searchQuery, true))
        }
    }

    // Filter flashcards
    val filteredFlashcards = remember(flashcards, searchQuery, selectedSubjectFilter, selectedCategory) {
        if (selectedCategory != "All" && !selectedCategory.startsWith("Flashcards")) emptyList()
        else flashcards.filter {
            (selectedSubjectFilter == "All" || it.subject.equals(selectedSubjectFilter, true)) &&
            (searchQuery.isBlank() || it.front.contains(searchQuery, true) || it.back.contains(searchQuery, true))
        }
    }

    // Filter questions
    val filteredQuestions = remember(questions, searchQuery, selectedSubjectFilter, selectedCategory) {
        if (selectedCategory != "All" && !selectedCategory.startsWith("Questions")) emptyList()
        else questions.filter {
            (selectedSubjectFilter == "All" || it.subject.equals(selectedSubjectFilter, true)) &&
            (searchQuery.isBlank() || it.questionText.contains(searchQuery, true))
        }
    }

    // Filter boards
    val filteredBoards = remember(boards, searchQuery, selectedCategory) {
        if (selectedCategory != "All" && !selectedCategory.startsWith("Boards")) emptyList()
        else boards.filter {
            searchQuery.isBlank() || it.title.contains(searchQuery, true)
        }
    }

    val totalItems = filteredNotes.size + filteredFlashcards.size + filteredQuestions.size + filteredBoards.size

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "My Library 📚",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Your private study notes, cards, solved questions & boards",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search your private library...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = IndigoPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input"),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Categories Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subject Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(subjects) { subj ->
                    SuggestionChip(
                        onClick = { selectedSubjectFilter = subj },
                        label = {
                            Text(
                                text = subj,
                                fontSize = 11.sp,
                                fontWeight = if (selectedSubjectFilter == subj) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedSubjectFilter == subj) IndigoPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selectedSubjectFilter == subj) IndigoPrimary else BorderLight
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (totalItems == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 44.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No matching materials found", fontWeight = FontWeight.Bold)
                        Text("Try a different search term or category filter.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    // Notes Section
                    if (filteredNotes.isNotEmpty()) {
                        item {
                            Text("Notes (${filteredNotes.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = IndigoPrimary)
                        }
                        items(filteredNotes) { note ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenNote(note) }
                                    .testTag("lib_note_${note.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("📝", fontSize = 24.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("${note.subject} • ${note.topic}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // Flashcards Section
                    if (filteredFlashcards.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Flashcards (${filteredFlashcards.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = IndigoPrimary)
                        }
                        items(filteredFlashcards) { card ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenFlashcards() }
                                    .testTag("lib_flashcard_${card.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("🧠", fontSize = 24.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(card.front, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Answer: ${card.back}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    // Questions Section
                    if (filteredQuestions.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Questions Solved (${filteredQuestions.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = IndigoPrimary)
                        }
                        items(filteredQuestions) { q ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPractice() }
                                    .testTag("lib_question_${q.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (q.isCorrect) "✅" else "✍️", fontSize = 22.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(q.questionText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${q.subject} • ${q.difficulty} • Correct Answer: ${q.correctAnswer}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // Boards Section
                    if (filteredBoards.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Saved Boards (${filteredBoards.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = IndigoPrimary)
                        }
                        items(filteredBoards) { board ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenBoard() }
                                    .testTag("lib_board_${board.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (board.type == "Blackboard") "🟢" else "⚪", fontSize = 22.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(board.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("${board.type} • ${board.notesSummary}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
