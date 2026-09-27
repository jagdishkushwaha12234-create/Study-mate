package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.remote.FirebaseStudySync
import com.example.data.remote.GeminiApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

class StudyRepository(private val context: Context) {
    private val TAG = "StudyRepository"
    private val db = AppDatabase.getDatabase(context)
    private val dao = db.studyDao()
    private val scope = CoroutineScope(Dispatchers.IO)

    // Current active student profile
    private val _userProfile = MutableStateFlow(
        UserProfile(
            uid = FirebaseStudySync.getCurrentUserId(),
            name = "Aarav Sharma",
            email = "aarav.student@studymate.ai",
            grade = "Class 10",
            curriculum = "CBSE",
            preferredLanguage = "English",
            subjects = listOf("Mathematics", "Science", "Social Science", "English", "Computer Science"),
            learningGoal = "Exam preparation",
            dailyGoalMinutes = 30,
            xp = 420,
            streak = 5,
            isPremium = false,
            avatarId = "owl_scholar",
            aiExplanationLevel = "Normal"
        )
    )
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    // Reactive streams strictly keyed by current user UID
    val notes: Flow<List<StudyNote>> = _userProfile.flatMapLatest { profile ->
        dao.getNotesForUser(profile.uid)
    }

    val flashcards: Flow<List<Flashcard>> = _userProfile.flatMapLatest { profile ->
        dao.getFlashcardsForUser(profile.uid)
    }

    val questions: Flow<List<GeneratedQuestion>> = _userProfile.flatMapLatest { profile ->
        dao.getQuestionsForUser(profile.uid)
    }

    val tutorMessages: Flow<List<TutorMessage>> = _userProfile.flatMapLatest { profile ->
        dao.getTutorMessages(profile.uid)
    }

    val boardDrawings: Flow<List<BoardDrawing>> = _userProfile.flatMapLatest { profile ->
        dao.getBoardDrawings(profile.uid)
    }

    val reminders: Flow<List<StudyReminder>> = _userProfile.flatMapLatest { profile ->
        dao.getReminders(profile.uid)
    }

    init {
        scope.launch {
            seedInitialDataIfEmpty()
        }
    }

    fun updateUserProfile(updated: UserProfile) {
        _userProfile.value = updated
        scope.launch {
            FirebaseStudySync.saveUserProfile(updated)
        }
    }

    fun addXp(amount: Int, reason: String = "") {
        val current = _userProfile.value
        val newXp = current.xp + amount
        val updated = current.copy(xp = newXp)
        _userProfile.value = updated
        scope.launch {
            checkAndUnlockBadges(newXp)
            FirebaseStudySync.saveUserProfile(updated)
        }
    }

    private suspend fun checkAndUnlockBadges(xp: Int) {
        val current = _userProfile.value
        val badges = current.unlockedBadges.toMutableList()
        if (xp >= 100 && !badges.contains("first_100_xp")) badges.add("first_100_xp")
        if (xp >= 500 && !badges.contains("xp_master_500")) badges.add("xp_master_500")
        if (current.streak >= 7 && !badges.contains("streak_7")) badges.add("streak_7")
        if (badges.size != current.unlockedBadges.size) {
            val updated = current.copy(unlockedBadges = badges)
            _userProfile.value = updated
            FirebaseStudySync.saveUserProfile(updated)
        }
    }

    // --- AI Tutor ---
    suspend fun sendTutorMessage(
        text: String,
        subject: String = "Science",
        topic: String = "General",
        enableHighThinking: Boolean = false
    ): Result<String> {
        val profile = _userProfile.value
        val userMsg = TutorMessage(
            id = UUID.randomUUID().toString(),
            userId = profile.uid,
            role = "user",
            content = text,
            subject = subject,
            topic = topic
        )
        dao.insertTutorMessage(userMsg)

        val systemPrompt = """
            You are StudyMate AI, a patient, encouraging, friendly personal student tutor.
            Student Details:
            - Name: ${profile.name}
            - Grade: ${profile.grade}
            - Curriculum: ${profile.curriculum}
            - Preferred Language: ${profile.preferredLanguage}
            - AI Explanation Level: ${profile.aiExplanationLevel} (Simple, Normal, Detailed)

            Tutoring Guidelines:
            1. Adapt explanations directly to a ${profile.grade} student.
            2. When Simple explanation is requested, use very clear real-world analogies, short sentences, and everyday examples.
            3. Do not just hand out answers to homework or conceptual questions! Provide the concept first, hints, step-by-step working, and a similar example.
            4. At the end, ask a friendly follow-up check-in question to verify the student understood.
            5. Be motivating and supportive.
        """.trimIndent()

        val recentMessages = dao.getTutorMessages(profile.uid).first().takeLast(6).map {
            Pair(it.role, it.content)
        }

        val modelToUse = if (enableHighThinking) {
            GeminiApiClient.MODEL_PRO_REASONING
        } else {
            GeminiApiClient.MODEL_FLASH_GENERAL
        }

        val responseResult = GeminiApiClient.generateContent(
            prompt = text,
            model = modelToUse,
            systemInstruction = systemPrompt,
            enableHighThinking = enableHighThinking,
            conversationHistory = recentMessages
        )

        return responseResult.map { replyText ->
            val aiMsg = TutorMessage(
                id = UUID.randomUUID().toString(),
                userId = profile.uid,
                role = "model",
                content = replyText,
                subject = subject,
                topic = topic,
                thinkingSummary = if (enableHighThinking) "Processed with deep step-by-step reasoning." else ""
            )
            dao.insertTutorMessage(aiMsg)
            addXp(15, "AI Tutor Chat")
            replyText
        }
    }

    suspend fun clearTutorChat() {
        val uid = _userProfile.value.uid
        dao.clearTutorMessages(uid)
    }

    // --- AI Generated Notes from Session or Document ---
    suspend fun generateNotesFromContent(
        sourceTitle: String,
        content: String,
        subject: String,
        topic: String,
        sourceType: String = "AI Tutor"
    ): Result<StudyNote> {
        val profile = _userProfile.value
        val prompt = """
            Generate comprehensive structured study notes from the following text for a ${profile.grade} (${profile.curriculum}) student in ${profile.preferredLanguage}.
            Content:
            $content

            Respond in raw JSON format with these exact keys:
            {
              "title": "Topic title",
              "keyConcepts": "Bullet points of key concepts separated by newlines",
              "simpleExplanation": "Easy, engaging explanation in simple language",
              "importantDefinitions": "Key terms and definitions",
              "examples": "Practical real-world examples",
              "summary": "Quick revision summary in 2-3 sentences",
              "practiceQuestions": "3 quick check questions with answers"
            }
        """.trimIndent()

        val result = GeminiApiClient.generateContent(
            prompt = prompt,
            model = GeminiApiClient.MODEL_PRO_REASONING,
            enableHighThinking = false
        )

        return result.mapCatching { jsonText ->
            val cleanedJson = jsonText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val json = JSONObject(cleanedJson)
            val note = StudyNote(
                id = UUID.randomUUID().toString(),
                userId = profile.uid,
                subject = subject,
                topic = topic,
                title = json.optString("title", sourceTitle),
                keyConcepts = json.optString("keyConcepts", "Core concepts extracted from session"),
                simpleExplanation = json.optString("simpleExplanation", content),
                importantDefinitions = json.optString("importantDefinitions", ""),
                examples = json.optString("examples", ""),
                summary = json.optString("summary", "Summary of $sourceTitle"),
                practiceQuestions = json.optString("practiceQuestions", ""),
                source = sourceType
            )
            dao.insertNote(note)
            addXp(25, "Generated Study Notes")
            note
        }
    }

    // --- Image / OCR to Notes ---
    suspend fun analyzeImageToNotes(bitmap: Bitmap, userPrompt: String = "Convert this textbook / worksheet page into study notes"): Result<StudyNote> {
        val profile = _userProfile.value
        val prompt = """
            $userPrompt
            Please extract and structure this study material for a ${profile.grade} student.
            Return strict JSON with keys:
            {
              "title": "Main topic title",
              "subject": "Identified Subject (e.g. Science, Mathematics, English)",
              "topic": "Topic Name",
              "keyConcepts": "Key concepts bullet points",
              "simpleExplanation": "Simple clear explanation",
              "importantDefinitions": "Key definitions",
              "examples": "Worked examples or practical cases",
              "summary": "Quick revision summary",
              "practiceQuestions": "Practice questions with answers"
            }
        """.trimIndent()

        val result = GeminiApiClient.generateContent(
            prompt = prompt,
            model = GeminiApiClient.MODEL_PRO_REASONING,
            enableHighThinking = true,
            imageBitmap = bitmap
        )

        return result.mapCatching { jsonText ->
            val cleaned = jsonText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val json = JSONObject(cleaned)
            val note = StudyNote(
                id = UUID.randomUUID().toString(),
                userId = profile.uid,
                subject = json.optString("subject", "Science"),
                topic = json.optString("topic", "Extracted Material"),
                title = json.optString("title", "Scanned Notes"),
                keyConcepts = json.optString("keyConcepts", ""),
                simpleExplanation = json.optString("simpleExplanation", ""),
                importantDefinitions = json.optString("importantDefinitions", ""),
                examples = json.optString("examples", ""),
                summary = json.optString("summary", ""),
                practiceQuestions = json.optString("practiceQuestions", ""),
                source = "Image Scan"
            )
            dao.insertNote(note)
            addXp(30, "Image to Notes")
            note
        }
    }

    // --- Never Repeat Question Generator ---
    suspend fun generateNeverRepeatQuestions(
        subject: String,
        topic: String,
        difficulty: String = "Medium",
        count: Int = 3
    ): Result<List<GeneratedQuestion>> {
        val profile = _userProfile.value
        val existingHashes = dao.getExistingQuestionHashes(profile.uid)
        val existingNormalized = dao.getExistingNormalizedQuestions(profile.uid).takeLast(20)

        val prompt = """
            Generate $count fresh, non-repetitive learning questions for a student in ${profile.grade} (${profile.curriculum}).
            Subject: $subject
            Topic: $topic
            Difficulty: $difficulty
            Language: ${profile.preferredLanguage}

            CRITICAL MANDATE - NEVER REPEAT QUESTIONS:
            The student has already solved questions with the following concepts/phrases:
            ${existingNormalized.joinToString("; ")}
            Do NOT reuse any of these questions or slight variations. Create novel scenarios, different numbers, or test different aspects of $topic.

            Respond with a strict JSON array of objects:
            [
              {
                "type": "MCQ",
                "question": "Question text here?",
                "options": ["Option A", "Option B", "Option C", "Option D"],
                "answer": "Option A",
                "explanation": "Step-by-step why this is correct."
              }
            ]
        """.trimIndent()

        val result = GeminiApiClient.generateContent(
            prompt = prompt,
            model = GeminiApiClient.MODEL_FLASH_LITE,
            enableHighThinking = false
        )

        return result.mapCatching { jsonText ->
            val cleaned = jsonText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val array = JSONArray(cleaned)
            val generatedList = mutableListOf<GeneratedQuestion>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val qText = item.getString("question")
                val normText = normalizeQuestionText(qText)
                val hash = sha256(normText)

                // Duplicate guard
                if (existingHashes.contains(hash)) {
                    continue // Skip duplicate
                }

                val optionsArr = item.optJSONArray("options")
                val optionsList = mutableListOf<String>()
                if (optionsArr != null) {
                    for (j in 0 until optionsArr.length()) {
                        optionsList.add(optionsArr.getString(j))
                    }
                }

                val question = GeneratedQuestion(
                    id = UUID.randomUUID().toString(),
                    userId = profile.uid,
                    subject = subject,
                    topic = topic,
                    difficulty = difficulty,
                    type = item.optString("type", "MCQ"),
                    questionText = qText,
                    optionsJson = JSONArray(optionsList).toString(),
                    correctAnswer = item.getString("answer"),
                    explanation = item.optString("explanation", ""),
                    questionHash = hash,
                    normalizedText = normText
                )
                generatedList.add(question)
            }

            dao.insertQuestions(generatedList)
            generatedList
        }
    }

    suspend fun recordQuestionAnswer(questionId: String, studentAnswer: String, isCorrect: Boolean) {
        val profile = _userProfile.value
        val questionsList = dao.getQuestionsForUser(profile.uid).first()
        val target = questionsList.find { it.id == questionId } ?: return

        val updated = target.copy(
            wasAnswered = true,
            isCorrect = isCorrect,
            studentAnswer = studentAnswer
        )
        dao.updateQuestion(updated)

        if (isCorrect) {
            val xpGained = if (target.difficulty.equals("Hard", true)) 20 else 10
            addXp(xpGained, "Solved Question")
        }
    }

    // --- Automatic Flashcards ---
    suspend fun generateFlashcards(subject: String, topic: String, count: Int = 4): Result<List<Flashcard>> {
        val profile = _userProfile.value
        val prompt = """
            Create $count high-yield flashcards for a ${profile.grade} student.
            Subject: $subject
            Topic: $topic
            Language: ${profile.preferredLanguage}

            Respond with strict JSON array:
            [
              {
                "front": "Term or Concept Question",
                "back": "Clear concise explanation or definition",
                "difficulty": "Easy"
              }
            ]
        """.trimIndent()

        val result = GeminiApiClient.generateContent(
            prompt = prompt,
            model = GeminiApiClient.MODEL_FLASH_LITE
        )

        return result.mapCatching { jsonText ->
            val cleaned = jsonText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val array = JSONArray(cleaned)
            val cards = mutableListOf<Flashcard>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                cards.add(
                    Flashcard(
                        id = UUID.randomUUID().toString(),
                        userId = profile.uid,
                        subject = subject,
                        topic = topic,
                        front = item.getString("front"),
                        back = item.getString("back"),
                        difficulty = item.optString("difficulty", "Medium")
                    )
                )
            }
            dao.insertFlashcards(cards)
            addXp(15, "Created Flashcards")
            cards
        }
    }

    suspend fun updateFlashcardMastery(cardId: String, known: Boolean) {
        val profile = _userProfile.value
        val cards = dao.getFlashcardsForUser(profile.uid).first()
        val card = cards.find { it.id == cardId } ?: return
        val newMastery = if (known) minOf(100, card.mastery + 25) else maxOf(0, card.mastery - 20)
        val updated = card.copy(
            isKnown = known,
            mastery = newMastery,
            reviewCount = card.reviewCount + 1,
            lastReviewed = System.currentTimeMillis()
        )
        dao.updateFlashcard(updated)
        addXp(5, "Reviewed Flashcard")
    }

    // --- Blackboard / Whiteboard AI Assistant ---
    suspend fun solveOrExplainBoard(
        title: String,
        transcriptionOrNotes: String,
        type: String,
        bitmap: Bitmap? = null
    ): Result<String> {
        val profile = _userProfile.value
        val prompt = """
            The student is working on an interactive $type.
            Board Title / Problem: $title
            Content / Working: $transcriptionOrNotes

            Student Level: ${profile.grade} (${profile.curriculum})
            Please:
            1. If it's a math equation or science question, solve it step-by-step showing the method and logic.
            2. If there's a mistake in the work, gently highlight where the error occurred and how to fix it.
            3. Provide a clear, simple recap.
            4. Provide 1 similar check question for the student to try.
        """.trimIndent()

        return GeminiApiClient.generateContent(
            prompt = prompt,
            model = GeminiApiClient.MODEL_PRO_REASONING,
            enableHighThinking = true,
            imageBitmap = bitmap
        ).onSuccess {
            addXp(20, "Board AI Solver")
        }
    }

    suspend fun saveBoardDrawing(drawing: BoardDrawing) {
        dao.insertBoardDrawing(drawing)
    }

    // --- Reminders ---
    suspend fun addReminder(reminder: StudyReminder) {
        dao.insertReminder(reminder)
    }

    suspend fun deleteReminder(id: String) {
        dao.deleteReminder(id, _userProfile.value.uid)
    }

    // --- Isolation Wipe ---
    suspend fun wipeUserStudyHistory() {
        val uid = _userProfile.value.uid
        dao.deleteAllNotesForUser(uid)
        dao.deleteAllFlashcardsForUser(uid)
        dao.deleteAllQuestionsForUser(uid)
        dao.clearTutorMessages(uid)
    }

    // --- Helpers ---
    private fun normalizeQuestionText(text: String): String {
        return text.lowercase().replace(Regex("[^a-z0-9]"), "")
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private suspend fun seedInitialDataIfEmpty() {
        val uid = _userProfile.value.uid
        val existingNotes = dao.getNotesForUser(uid).first()
        if (existingNotes.isEmpty()) {
            dao.insertNote(
                StudyNote(
                    id = "note_sample_1",
                    userId = uid,
                    subject = "Science",
                    topic = "Force and Pressure",
                    title = "Force and Pressure Quick Notes",
                    keyConcepts = "• Force is a push or pull on an object.\n• Pressure = Force / Area.\n• Smaller area exerts greater pressure.",
                    simpleExplanation = "Imagine cutting an apple with a sharp knife versus a blunt one. The sharp knife has a tiny edge (small area), so your push exerts high pressure and slices easily!",
                    importantDefinitions = "• Pascal (Pa): The SI unit of pressure (1 Newton per square meter).\n• Friction: Contact force opposing motion.",
                    examples = "High-heeled shoes sink into soft mud while broad flat sneakers do not because flat soles spread out the weight over a wider area.",
                    summary = "Forces can change speed or direction. Pressure increases when force increases or contact area decreases.",
                    practiceQuestions = "Q: Why do school bags have broad straps?\nA: Broad straps increase surface area, reducing pressure on shoulders.",
                    source = "AI Tutor"
                )
            )

            dao.insertFlashcard(
                Flashcard(
                    id = "fc_1",
                    userId = uid,
                    subject = "Science",
                    topic = "Force and Pressure",
                    front = "What is the formula for Pressure?",
                    back = "Pressure = Force / Area (P = F / A)",
                    difficulty = "Easy",
                    mastery = 80,
                    isKnown = true
                )
            )
            dao.insertFlashcard(
                Flashcard(
                    id = "fc_2",
                    userId = uid,
                    subject = "Mathematics",
                    topic = "Fractions",
                    front = "How do you divide two fractions?",
                    back = "Multiply the first fraction by the reciprocal (flip) of the second fraction.",
                    difficulty = "Medium",
                    mastery = 40,
                    isKnown = false
                )
            )

            dao.insertQuestion(
                GeneratedQuestion(
                    id = "q_1",
                    userId = uid,
                    subject = "Science",
                    topic = "Force and Pressure",
                    difficulty = "Medium",
                    type = "MCQ",
                    questionText = "Which of the following creates the highest pressure on the ground?",
                    optionsJson = JSONArray(listOf("An elephant standing on four broad feet", "A woman wearing a pointed stiletto heel", "A heavy truck with 10 wide tires", "A person lying flat on a mattress")).toString(),
                    correctAnswer = "A woman wearing a pointed stiletto heel",
                    explanation = "Pressure equals Force divided by Area. The pointed heel has an extremely small contact area, concentrating the person's body weight onto a tiny surface.",
                    questionHash = sha256("whichofthefollowingcreatesthehighestpressureontheground"),
                    normalizedText = "whichofthefollowingcreatesthehighestpressureontheground"
                )
            )

            dao.insertReminder(
                StudyReminder(
                    id = "rem_1",
                    userId = uid,
                    title = "Science Revision: Force & Pressure",
                    type = "Revision",
                    hour = 19,
                    minute = 0
                )
            )
        }
    }
}
