package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudyNote
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    notes: List<StudyNote>,
    onAnalyzeImageToNotes: suspend (Bitmap, String) -> Result<StudyNote>,
    onGenerateFromText: suspend (title: String, text: String, subject: String, topic: String) -> Result<StudyNote>,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedNote by remember { mutableStateOf<StudyNote?>(null) }
    var showScanDialog by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var scanPrompt by remember { mutableStateOf("Convert this textbook page into easy revision notes") }
    var chapterTextInput by remember { mutableStateOf("") }
    var chapterTitleInput by remember { mutableStateOf("Chapter 4: Heat and Temperature") }
    var chapterSubjectInput by remember { mutableStateOf("Science") }
    var searchFilter by remember { mutableStateOf("") }

    val filteredNotes = remember(notes, searchFilter) {
        if (searchFilter.isBlank()) notes
        else notes.filter {
            it.title.contains(searchFilter, ignoreCase = true) ||
            it.subject.contains(searchFilter, ignoreCase = true) ||
            it.topic.contains(searchFilter, ignoreCase = true)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (selectedNote != null) {
            // Note Detail Viewer
            NoteDetailView(
                note = selectedNote!!,
                onBack = { selectedNote = null }
            )
        } else {
            // Notes List & Creation
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("notes_back_button")) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "Study Notes",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { showScanDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("scan_notes_header_button")
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Image / PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it },
                    placeholder = { Text("Search your notes...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_search_input"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (filteredNotes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📚", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No notes found",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Use AI Tutor or Scan Image/PDF to generate structured notes.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredNotes) { note ->
                            NoteCard(note = note, onClick = { selectedNote = note })
                        }
                    }
                }
            }
        }
    }

    // Scan / Upload Modal
    if (showScanDialog) {
        AlertDialog(
            onDismissRequest = { if (!isProcessing) showScanDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📸", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Image / PDF to Notes", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Paste text or choose a sample textbook page to process with Gemini 3.1 Pro:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = chapterTitleInput,
                        onValueChange = { chapterTitleInput = it },
                        label = { Text("Topic Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = chapterTextInput,
                        onValueChange = { chapterTextInput = it },
                        label = { Text("Paste textbook / chapter excerpt") },
                        placeholder = { Text("Heat transfer happens through conduction, convection, and radiation...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Sample Textbook Presets:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                chapterTitleInput = "Heat and Temperature"
                                chapterSubjectInput = "Science"
                                chapterTextInput = "Heat flows from a hotter body to a colder body. Conduction requires physical contact in solids. Convection happens in fluids via circular currents. Radiation needs no medium and travels as electromagnetic waves."
                            },
                            label = { Text("Heat (Science)", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                chapterTitleInput = "Pythagoras Theorem"
                                chapterSubjectInput = "Mathematics"
                                chapterTextInput = "In a right-angled triangle, the square of the hypotenuse is equal to the sum of the squares of the other two sides. Formula: a^2 + b^2 = c^2. Used in navigation and construction."
                            },
                            label = { Text("Pythagoras (Math)", fontSize = 11.sp) }
                        )
                    }

                    if (isProcessing) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Gemini 3.1 Pro is generating notes...", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val textToUse = if (chapterTextInput.isBlank()) {
                            "Heat transfer happens through conduction, convection, and radiation. In solids, conduction dominates."
                        } else chapterTextInput

                        coroutineScope.launch {
                            isProcessing = true
                            val res = onGenerateFromText(
                                chapterTitleInput,
                                textToUse,
                                chapterSubjectInput,
                                chapterTitleInput
                            )
                            res.onSuccess {
                                selectedNote = it
                                showScanDialog = false
                            }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing
                ) {
                    Text("Generate Notes ⚡")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showScanDialog = false },
                    enabled = !isProcessing
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun NoteCard(note: StudyNote, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("note_card_${note.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = IndigoContainer
                ) {
                    Text(
                        text = note.subject,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = IndigoPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Text(
                        text = note.source,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = note.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = note.simpleExplanation,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Topic: ${note.topic}",
                    fontSize = 11.sp,
                    color = IndigoPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Read Notes 📖",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = IndigoPrimary
                )
            }
        }
    }
}

@Composable
fun NoteDetailView(note: StudyNote, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("note_detail_back_button")) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(8.dp), color = IndigoContainer) {
                Text(
                    text = note.subject,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = IndigoPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "• ${note.source}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = note.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        NoteSectionCard(title = "💡 Simple Explanation", content = note.simpleExplanation)
        Spacer(modifier = Modifier.height(12.dp))

        NoteSectionCard(title = "🔑 Key Concepts", content = note.keyConcepts)
        Spacer(modifier = Modifier.height(12.dp))

        if (note.importantDefinitions.isNotBlank()) {
            NoteSectionCard(title = "📖 Important Definitions", content = note.importantDefinitions)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (note.examples.isNotBlank()) {
            NoteSectionCard(title = "🌟 Real-World Examples", content = note.examples)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (note.summary.isNotBlank()) {
            NoteSectionCard(title = "⚡ Quick Revision Summary", content = note.summary)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (note.practiceQuestions.isNotBlank()) {
            NoteSectionCard(title = "✍️ Practice Questions", content = note.practiceQuestions)
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun NoteSectionCard(title: String, content: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = IndigoPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
