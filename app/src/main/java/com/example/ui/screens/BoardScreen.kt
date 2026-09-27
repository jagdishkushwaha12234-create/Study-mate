package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BoardDrawing
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.util.UUID

data class DrawnStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float,
    val isHighlighter: Boolean = false
)

@Composable
fun BoardScreen(
    initialIsWhiteboard: Boolean = false,
    onSolveBoardWithAi: suspend (title: String, notes: String, type: String, bitmap: Bitmap?) -> Result<String>,
    onSaveBoard: suspend (BoardDrawing) -> Unit,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    var isWhiteboard by remember { mutableStateOf(initialIsWhiteboard) }
    var currentTool by remember { mutableStateOf("Pen") } // Pen, Highlighter, Eraser
    var selectedColor by remember { mutableStateOf(if (isWhiteboard) Color(0xFF1E293B) else ChalkWhite) }
    var strokeSize by remember { mutableFloatStateOf(6f) }

    val strokes = remember { mutableStateListOf<DrawnStroke>() }
    val undoneStrokes = remember { mutableStateListOf<DrawnStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    var boardProblemTitle by remember { mutableStateOf("2x + 5 = 15") }
    var showAiResultDialog by remember { mutableStateOf(false) }
    var aiSolutionText by remember { mutableStateOf("") }
    var isAiSolving by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }

    val blackboardColors = listOf(ChalkWhite, ChalkYellow, ChalkCyan, ChalkPink)
    val whiteboardColors = listOf(Color(0xFF0F172A), Color(0xFF2563EB), Color(0xFFDC2626), Color(0xFF16A34A))

    val currentPalette = if (isWhiteboard) whiteboardColors else blackboardColors

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Mode Switch & Tools
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("board_back_button")) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }

                        // Blackboard vs Whiteboard Toggle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(IndigoContainer)
                                .padding(2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (!isWhiteboard) BlackboardGreen else Color.Transparent,
                                modifier = Modifier
                                    .clickable {
                                        isWhiteboard = false
                                        selectedColor = ChalkWhite
                                    }
                                    .testTag("board_mode_blackboard")
                            ) {
                                Text(
                                    text = "Blackboard 🟢",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isWhiteboard) Color.White else IndigoPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isWhiteboard) Color.White else Color.Transparent,
                                modifier = Modifier
                                    .clickable {
                                        isWhiteboard = true
                                        selectedColor = Color(0xFF0F172A)
                                    }
                                    .testTag("board_mode_whiteboard")
                            ) {
                                Text(
                                    text = "Whiteboard ⚪",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isWhiteboard) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Ask AI Button
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    isAiSolving = true
                                    val type = if (isWhiteboard) "Whiteboard" else "Blackboard"
                                    val res = onSolveBoardWithAi(
                                        boardProblemTitle,
                                        "Equation or sketch drawn on the board by student: $boardProblemTitle. Strokes count: ${strokes.size}",
                                        type,
                                        null
                                    )
                                    res.onSuccess {
                                        aiSolutionText = it
                                        showAiResultDialog = true
                                    }
                                    isAiSolving = false
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("board_ask_ai_button")
                        ) {
                            if (isAiSolving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ask AI 🧠", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Formula / Equation Quick Input Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = boardProblemTitle,
                            onValueChange = { boardProblemTitle = it },
                            label = { Text("Problem / Formula Label", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("board_equation_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    val drawing = BoardDrawing(
                                        id = UUID.randomUUID().toString(),
                                        userId = "user_active",
                                        type = if (isWhiteboard) "Whiteboard" else "Blackboard",
                                        title = boardProblemTitle,
                                        strokesJson = "strokes_${strokes.size}",
                                        notesSummary = "Board saved with ${strokes.size} paths"
                                    )
                                    onSaveBoard(drawing)
                                    saveMessage = "Board saved to My Library! 📚"
                                }
                            },
                            modifier = Modifier.testTag("save_board_button")
                        ) {
                            Icon(Icons.Default.BookmarkBorder, contentDescription = "Save Board", tint = IndigoPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Drawing Tools Toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tool selection: Pen, Highlighter, Eraser
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                Triple("Pen", Icons.Default.Edit, 6f),
                                Triple("Highlighter", Icons.Default.Brush, 16f),
                                Triple("Eraser", Icons.Default.CleaningServices, 24f)
                            ).forEach { (toolName, icon, size) ->
                                val isSelected = currentTool == toolName
                                IconButton(
                                    onClick = {
                                        currentTool = toolName
                                        strokeSize = size
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) IndigoContainer else Color.Transparent)
                                        .testTag("tool_$toolName")
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = toolName,
                                        tint = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Colors Palette
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            currentPalette.forEach { c ->
                                val isChosen = selectedColor == c && currentTool != "Eraser"
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            2.dp,
                                            if (isChosen) IndigoPrimary else Color.Transparent,
                                            CircleShape
                                        )
                                        .clickable {
                                            selectedColor = c
                                            if (currentTool == "Eraser") currentTool = "Pen"
                                        }
                                )
                            }
                        }

                        // Undo, Redo, Clear
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = {
                                    if (strokes.isNotEmpty()) {
                                        val last = strokes.removeAt(strokes.size - 1)
                                        undoneStrokes.add(last)
                                    }
                                },
                                enabled = strokes.isNotEmpty(),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                            }

                            IconButton(
                                onClick = {
                                    if (undoneStrokes.isNotEmpty()) {
                                        val restored = undoneStrokes.removeAt(undoneStrokes.size - 1)
                                        strokes.add(restored)
                                    }
                                },
                                enabled = undoneStrokes.isNotEmpty(),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                            }

                            IconButton(
                                onClick = {
                                    strokes.clear()
                                    undoneStrokes.clear()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (saveMessage != null) {
                Surface(
                    color = XpGreenContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = saveMessage!!,
                        color = XpGreenDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Interactive Drawing Canvas
            val canvasBg = if (isWhiteboard) Color(0xFFFAFAFA) else BlackboardGreen
            val eraserColor = canvasBg

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(canvasBg)
                    .border(
                        4.dp,
                        if (isWhiteboard) BorderLight else BlackboardFrame,
                        RoundedCornerShape(16.dp)
                    )
                    .pointerInput(currentTool, selectedColor, strokeSize) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentPoints = listOf(offset)
                                undoneStrokes.clear()
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                currentPoints = currentPoints + change.position
                            },
                            onDragEnd = {
                                if (currentPoints.isNotEmpty()) {
                                    val isEraser = currentTool == "Eraser"
                                    val isHighlighter = currentTool == "Highlighter"
                                    strokes.add(
                                        DrawnStroke(
                                            points = currentPoints,
                                            color = if (isEraser) eraserColor else selectedColor,
                                            strokeWidth = strokeSize,
                                            isHighlighter = isHighlighter
                                        )
                                    )
                                    currentPoints = emptyList()
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Render completed strokes
                    strokes.forEach { stroke ->
                        if (stroke.points.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke.points.first().x, stroke.points.first().y)
                                for (i in 1 until stroke.points.size) {
                                    lineTo(stroke.points[i].x, stroke.points[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = if (stroke.isHighlighter) stroke.color.copy(alpha = 0.35f) else stroke.color,
                                style = Stroke(
                                    width = stroke.strokeWidth,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    // Render active in-progress stroke
                    if (currentPoints.size > 1) {
                        val path = Path().apply {
                            moveTo(currentPoints.first().x, currentPoints.first().y)
                            for (i in 1 until currentPoints.size) {
                                lineTo(currentPoints[i].x, currentPoints[i].y)
                            }
                        }
                        val isEraser = currentTool == "Eraser"
                        val isHighlighter = currentTool == "Highlighter"
                        drawPath(
                            path = path,
                            color = if (isEraser) eraserColor else if (isHighlighter) selectedColor.copy(alpha = 0.35f) else selectedColor,
                            style = Stroke(
                                width = strokeSize,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Empty canvas prompt tip
                if (strokes.isEmpty() && currentPoints.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isWhiteboard) "Whiteboard Ready" else "Chalkboard Ready",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isWhiteboard) Color(0xFF94A3B8) else Color(0x66FFFFFF)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Write math equations, draw diagrams or sketch concepts",
                                fontSize = 13.sp,
                                color = if (isWhiteboard) Color(0xFF94A3B8) else Color(0x55FFFFFF)
                            )
                        }
                    }
                }
            }
        }
    }

    // AI Solution / Feedback Dialog
    if (showAiResultDialog) {
        AlertDialog(
            onDismissRequest = { showAiResultDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🧠", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Board Analysis", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Problem: $boardProblemTitle",
                        fontWeight = FontWeight.Bold,
                        color = IndigoPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = aiSolutionText,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showAiResultDialog = false }) {
                    Text("Got It! 👍")
                }
            }
        )
    }
}
