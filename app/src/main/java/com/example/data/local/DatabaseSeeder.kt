package com.example.data.local

import androidx.room.withTransaction
import com.example.security.PasswordHasher

object DatabaseSeeder {

    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.userDao().countUsers() > 0) return

        val now = System.currentTimeMillis()
        val oneDayMs = 86_400_000L

        db.withTransaction {
            val schoolDao = db.schoolDao()
            val userDao = db.userDao()
            val questionDao = db.questionDao()
            val examDao = db.examDao()
            val attemptDao = db.attemptDao()
            val auditSyncDao = db.auditSyncDao()

            // 1. Sample School
            schoolDao.upsertSchool(
                SchoolEntity(
                    id = 1L,
                    name = "Emerald Heights Secondary School",
                    motto = "Excellence, Integrity & Service",
                    address = "14 Awolowo Way, Ikeja, Lagos",
                    currentTerm = "Second Term",
                    academicSession = "2025/2026"
                )
            )

            // 2. Classes
            val ss3Id = schoolDao.insertClass(ClassRoomEntity(name = "SS 3 Science", level = "Senior Secondary 3"))
            val ss2Id = schoolDao.insertClass(ClassRoomEntity(name = "SS 2 Science", level = "Senior Secondary 2"))
            val jss3Id = schoolDao.insertClass(ClassRoomEntity(name = "JSS 3A", level = "Junior Secondary 3"))

            // 3. Subjects
            val mathId = schoolDao.insertSubject(SubjectEntity(name = "Mathematics", code = "MTH"))
            val engId = schoolDao.insertSubject(SubjectEntity(name = "English Language", code = "ENG"))
            val phyId = schoolDao.insertSubject(SubjectEntity(name = "Physics", code = "PHY"))
            val bioId = schoolDao.insertSubject(SubjectEntity(name = "Biology", code = "BIO"))
            val chmId = schoolDao.insertSubject(SubjectEntity(name = "Chemistry", code = "CHM"))

            // 4. Users: 1 Admin, 3 Teachers, 20 Students
            fun hashedUser(
                code: String,
                name: String,
                role: UserRole,
                secret: String,
                classId: Long? = null,
                subjectsCsv: String = ""
            ): UserEntity {
                val salt = PasswordHasher.generateSalt()
                val hash = PasswordHasher.hashPassword(secret, salt)
                return UserEntity(
                    userCode = code,
                    fullName = name,
                    role = role,
                    passwordHash = hash,
                    salt = salt,
                    classId = classId,
                    subjectIdsCsv = subjectsCsv
                )
            }

            val adminId = userDao.insertUser(
                hashedUser("ADM001", "Dr. Babatunde Adeyemi", UserRole.ADMIN, "admin123")
            )
            val teacher1Id = userDao.insertUser(
                hashedUser("TCH001", "Mrs. Ngozi Okafor", UserRole.TEACHER, "teach123", subjectsCsv = "$mathId,$phyId")
            )
            val teacher2Id = userDao.insertUser(
                hashedUser("TCH002", "Mr. Ibrahim Danjuma", UserRole.TEACHER, "teach123", subjectsCsv = "$bioId,$chmId")
            )
            val teacher3Id = userDao.insertUser(
                hashedUser("TCH003", "Miss Funke Balogun", UserRole.TEACHER, "teach123", subjectsCsv = "$engId")
            )

            val studentNames = listOf(
                "Chukwuemeka Obi" to ss3Id,
                "Aisha Bello" to ss3Id,
                "Oluwaseun Adeola" to ss3Id,
                "Zainab Musa" to ss3Id,
                "Tunde Bakare" to ss3Id,
                "Chidinma Nwosu" to ss3Id,
                "Yusuf Abdullahi" to ss3Id,
                "Blessing Okonkwo" to ss3Id,
                "Damilola Adesina" to ss3Id,
                "Kelechi Eze" to ss3Id,
                "Fatima Abubakar" to ss2Id,
                "Samuel Adebayo" to ss2Id,
                "Grace Udoh" to ss2Id,
                "Sadiq Usman" to ss2Id,
                "Ifeoma Okafor" to ss2Id,
                "Emeka Nwachukwu" to jss3Id,
                "Halima Lawal" to jss3Id,
                "Babatunde Ogunleye" to jss3Id,
                "Miracle Bassey" to jss3Id,
                "Abdulrahman Garba" to jss3Id
            )

            val studentIds = studentNames.mapIndexed { index, (name, clsId) ->
                val code = "STD%03d".format(index + 1)
                userDao.insertUser(hashedUser(code, name, UserRole.STUDENT, "1234", classId = clsId))
            }

            // 5. Question Bank (Mathematics, Biology, Physics, Chemistry, English)
            val mathQ1 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Trigonometry",
                    type = QuestionType.MCQ,
                    promptText = "In the right-angled triangle ABC shown above (∠B = 90°), which ratio equals sin θ?",
                    imageUri = "drawable://img_geometry_triangle",
                    optionsJson = JsonCodec.encodeStringList(listOf("c / b", "a / b", "c / a", "b / c")),
                    correctAnswer = "c / b",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )
            val mathQ2 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Algebra & Indices",
                    type = QuestionType.MCQ,
                    promptText = "Simplify: (2x² × 3x³) ÷ x⁴",
                    optionsJson = JsonCodec.encodeStringList(listOf("6x", "5x", "6x²", "6x⁹")),
                    correctAnswer = "6x",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )
            val mathQ3 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Surds & Radicals",
                    type = QuestionType.MCQ,
                    promptText = "Evaluate √50 + √18 − √8 in simplest surd form.",
                    optionsJson = JsonCodec.encodeStringList(listOf("6√2", "8√2", "4√2", "10√2")),
                    correctAnswer = "6√2",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher1Id
                )
            )
            val mathQ4 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Quadratic Equations",
                    type = QuestionType.MCQ,
                    promptText = "Find the roots of x² − 5x + 6 = 0.",
                    optionsJson = JsonCodec.encodeStringList(listOf("x = 2 or x = 3", "x = −2 or x = −3", "x = 1 or x = 6", "x = −1 or x = 6")),
                    correctAnswer = "x = 2 or x = 3",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher1Id
                )
            )
            val mathQ5 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Mensuration",
                    type = QuestionType.MCQ,
                    promptText = "Calculate the area of a circle of radius 7 cm (take π = 22/7).",
                    optionsJson = JsonCodec.encodeStringList(listOf("154 cm²", "44 cm²", "77 cm²", "308 cm²", "144 cm²")),
                    correctAnswer = "154 cm²",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )
            val mathQ6 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Geometry",
                    type = QuestionType.TRUE_FALSE,
                    promptText = "The sum of exterior angles of any convex polygon is 360°.",
                    optionsJson = JsonCodec.encodeStringList(listOf("True", "False")),
                    correctAnswer = "True",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )
            val mathQ7 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Pythagoras Theorem",
                    type = QuestionType.FILL_BLANK,
                    promptText = "In a right-angled triangle with legs 6 cm and 8 cm, the hypotenuse is ____ cm.",
                    optionsJson = JsonCodec.encodeStringList(emptyList()),
                    correctAnswer = "10",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )
            val mathQ8 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Logarithms",
                    type = QuestionType.MCQ,
                    promptText = "If log₁₀(x) = 3, what is the value of x?",
                    optionsJson = JsonCodec.encodeStringList(listOf("1000", "30", "100", "300")),
                    correctAnswer = "1000",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher1Id
                )
            )
            val mathQ9 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Differentiation",
                    type = QuestionType.MCQ,
                    promptText = "Find dy/dx if y = 3x⁴ − 2x + 7.",
                    optionsJson = JsonCodec.encodeStringList(listOf("12x³ − 2", "12x³ + 7", "3x³ − 2", "4x³ − 2")),
                    correctAnswer = "12x³ − 2",
                    marks = 2, difficulty = "Hard", createdByUserId = teacher1Id
                )
            )
            val mathQ10 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = ss3Id, topic = "Probability",
                    type = QuestionType.MCQ,
                    promptText = "A fair die is tossed once. What is the probability of obtaining a prime number?",
                    optionsJson = JsonCodec.encodeStringList(listOf("1/2", "1/3", "2/3", "1/6")),
                    correctAnswer = "1/2",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher1Id
                )
            )

            // Biology Questions (SS 3 Science)
            val bioQ1 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = bioId, classId = ss3Id, topic = "Cell Biology",
                    type = QuestionType.MCQ,
                    promptText = "In the plant cell cross-section diagram above, which structure is labeled D?",
                    imageUri = "drawable://img_cell_diagram",
                    optionsJson = JsonCodec.encodeStringList(listOf("Nucleus", "Mitochondrion", "Golgi apparatus", "Ribosome")),
                    correctAnswer = "Nucleus",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher2Id
                )
            )
            val bioQ2 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = bioId, classId = ss3Id, topic = "Cell Biology",
                    type = QuestionType.MCQ,
                    promptText = "Which organelle contains chlorophyll for photosynthesis in green plants?",
                    imageUri = "drawable://img_cell_diagram",
                    optionsJson = JsonCodec.encodeStringList(listOf("Chloroplast", "Vacuole", "Cell wall", "Endoplasmic reticulum")),
                    correctAnswer = "Chloroplast",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher2Id
                )
            )
            val bioQ3 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = bioId, classId = ss3Id, topic = "Genetics",
                    type = QuestionType.MCQ,
                    promptText = "In Mendelian genetics, what is the phenotypic ratio of a monohybrid cross between two heterozygotes (Tt × Tt)?",
                    optionsJson = JsonCodec.encodeStringList(listOf("3 : 1", "1 : 2 : 1", "9 : 3 : 3 : 1", "1 : 1")),
                    correctAnswer = "3 : 1",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher2Id
                )
            )
            val bioQ4 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = bioId, classId = ss3Id, topic = "Ecology",
                    type = QuestionType.TRUE_FALSE,
                    promptText = "Nitrogen-fixing bacteria in root nodules of legumes convert atmospheric nitrogen into nitrates.",
                    optionsJson = JsonCodec.encodeStringList(listOf("True", "False")),
                    correctAnswer = "True",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher2Id
                )
            )
            val bioQ5 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = bioId, classId = ss3Id, topic = "Transport in Animals",
                    type = QuestionType.FILL_BLANK,
                    promptText = "The pigment in red blood cells responsible for oxygen transport is ____.",
                    optionsJson = JsonCodec.encodeStringList(emptyList()),
                    correctAnswer = "haemoglobin",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher2Id
                )
            )
            val bioQ6 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = bioId, classId = ss3Id, topic = "Respiration",
                    type = QuestionType.MCQ,
                    promptText = "Which gas is released as a by-product during aerobic respiration?",
                    optionsJson = JsonCodec.encodeStringList(listOf("CO₂", "O₂", "N₂", "H₂")),
                    correctAnswer = "CO₂",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher2Id
                )
            )

            // Physics & English Questions for SS 2 Science
            val phyQ1 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = phyId, classId = ss2Id, topic = "Mechanics",
                    type = QuestionType.MCQ,
                    promptText = "What is the SI unit of work and energy?",
                    optionsJson = JsonCodec.encodeStringList(listOf("Joule (J)", "Newton (N)", "Watt (W)", "Pascal (Pa)")),
                    correctAnswer = "Joule (J)",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )
            val phyQ2 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = phyId, classId = ss2Id, topic = "Motion",
                    type = QuestionType.MCQ,
                    promptText = "A body starts from rest and accelerates uniformly at 4 m/s² for 5 s. Find its final velocity.",
                    optionsJson = JsonCodec.encodeStringList(listOf("20 m/s", "9 m/s", "50 m/s", "10 m/s")),
                    correctAnswer = "20 m/s",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher1Id
                )
            )
            val phyQ3 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = phyId, classId = ss2Id, topic = "Electricity",
                    type = QuestionType.MCQ,
                    promptText = "According to Ohm's Law, if V = 12 V and R = 4 Ω, what is the current I?",
                    optionsJson = JsonCodec.encodeStringList(listOf("3 A", "48 A", "8 A", "0.33 A")),
                    correctAnswer = "3 A",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )
            val phyQ4 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = phyId, classId = ss2Id, topic = "Waves",
                    type = QuestionType.TRUE_FALSE,
                    promptText = "Sound waves can travel through a complete vacuum.",
                    optionsJson = JsonCodec.encodeStringList(listOf("True", "False")),
                    correctAnswer = "False",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )

            val engQ1 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = engId, classId = ss2Id, topic = "Lexis & Structure",
                    type = QuestionType.MCQ,
                    promptText = "Choose the option nearest in meaning to the underlined word: The principal gave a CANDID assessment of the students' conduct.",
                    optionsJson = JsonCodec.encodeStringList(listOf("Frank", "Harsh", "Biased", "Secret")),
                    correctAnswer = "Frank",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher3Id
                )
            )
            val engQ2 = questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = engId, classId = ss2Id, topic = "Concord",
                    type = QuestionType.MCQ,
                    promptText = "Neither the teacher nor the students ____ present at the assembly yesterday.",
                    optionsJson = JsonCodec.encodeStringList(listOf("were", "was", "is", "has been")),
                    correctAnswer = "were",
                    marks = 2, difficulty = "Medium", createdByUserId = teacher3Id
                )
            )

            // Extra Chemistry & JSS3 questions so all subjects have bank items
            questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = chmId, classId = ss3Id, topic = "Atomic Structure",
                    type = QuestionType.MCQ,
                    promptText = "What is the pH of a neutral aqueous solution at 25°C?",
                    optionsJson = JsonCodec.encodeStringList(listOf("7", "1", "14", "0")),
                    correctAnswer = "7",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher2Id
                )
            )
            questionDao.insertQuestion(
                QuestionEntity(
                    subjectId = mathId, classId = jss3Id, topic = "Arithmetic",
                    type = QuestionType.MCQ,
                    promptText = "Convert 0.75 to a fraction in its lowest terms.",
                    optionsJson = JsonCodec.encodeStringList(listOf("3/4", "7/5", "1/4", "2/3")),
                    correctAnswer = "3/4",
                    marks = 2, difficulty = "Easy", createdByUserId = teacher1Id
                )
            )

            // 6. Sample Exams
            // Exam 1: Active WAEC Mock Mathematics for SS 3 Science (Ready for STD001..STD010 to take!)
            val exam1Id = examDao.insertExam(
                ExamEntity(
                    title = "WAEC Mock: Mathematics CBT",
                    subjectId = mathId,
                    classId = ss3Id,
                    examType = "WAEC Mock",
                    windowStartMillis = now - oneDayMs,
                    windowEndMillis = now + 14 * oneDayMs,
                    durationMinutes = 25,
                    questionCount = 8,
                    marksPerQuestion = 2,
                    passMarkPercent = 50,
                    selectionMode = ExamSelectionMode.RANDOM_FROM_BANK,
                    shuffleQuestions = true,
                    shuffleOptions = true,
                    resultsReleased = false,
                    isPublished = true,
                    createdByUserId = teacher1Id
                )
            )

            // Exam 2: Active JAMB CBT Prep Biology for SS 3 Science (Released results for sample peers + ready for STD001!)
            val exam2Id = examDao.insertExam(
                ExamEntity(
                    title = "JAMB CBT: Biology & Cell Structure",
                    subjectId = bioId,
                    classId = ss3Id,
                    examType = "JAMB CBT",
                    windowStartMillis = now - oneDayMs,
                    windowEndMillis = now + 14 * oneDayMs,
                    durationMinutes = 20,
                    questionCount = 6,
                    marksPerQuestion = 2,
                    passMarkPercent = 50,
                    selectionMode = ExamSelectionMode.MANUAL,
                    manualQuestionIdsCsv = listOf(bioQ1, bioQ2, bioQ3, bioQ4, bioQ5, bioQ6).joinToString(","),
                    shuffleQuestions = true,
                    shuffleOptions = true,
                    resultsReleased = true,
                    isPublished = true,
                    createdByUserId = teacher2Id
                )
            )

            // Exam 3: SS 2 Science Physics Class Test
            examDao.insertExam(
                ExamEntity(
                    title = "Class Test: Physics Fundamentals",
                    subjectId = phyId,
                    classId = ss2Id,
                    examType = "Class Test",
                    windowStartMillis = now - oneDayMs,
                    windowEndMillis = now + 14 * oneDayMs,
                    durationMinutes = 15,
                    questionCount = 4,
                    marksPerQuestion = 2,
                    passMarkPercent = 50,
                    selectionMode = ExamSelectionMode.MANUAL,
                    manualQuestionIdsCsv = listOf(phyQ1, phyQ2, phyQ3, phyQ4).joinToString(","),
                    shuffleQuestions = true,
                    shuffleOptions = true,
                    resultsReleased = true,
                    isPublished = true,
                    createdByUserId = teacher1Id
                )
            )

            // Seed completed attempts for STD002..STD005 on Exam 2 (and STD001 on a past released diagnostic or Exam 2? Wait: leave Exam 1 fresh for STD001, and give STD002..STD005 completed attempts on Exam 1 & Exam 2 so analytics and Most-Missed Questions are immediately rich!)
            val bioQuestionEntities = listOf(
                Triple(bioQ1, "Nucleus", "Nucleus"),
                Triple(bioQ2, "Chloroplast", "Chloroplast"),
                Triple(bioQ3, "3 : 1", "1 : 2 : 1"), // commonly missed!
                Triple(bioQ4, "True", "True"),
                Triple(bioQ5, "haemoglobin", "myoglobin"), // commonly missed!
                Triple(bioQ6, "CO₂", "CO₂")
            )

            for (peerIndex in 1..4) {
                val peerStudentId = studentIds[peerIndex]
                val qIds = bioQuestionEntities.map { it.first }
                val optOrder = mapOf(
                    bioQ1 to listOf("Nucleus", "Mitochondrion", "Golgi apparatus", "Ribosome"),
                    bioQ2 to listOf("Chloroplast", "Vacuole", "Cell wall", "Endoplasmic reticulum"),
                    bioQ3 to listOf("3 : 1", "1 : 2 : 1", "9 : 3 : 3 : 1", "1 : 1"),
                    bioQ4 to listOf("True", "False"),
                    bioQ5 to emptyList(),
                    bioQ6 to listOf("CO₂", "O₂", "N₂", "H₂")
                )
                var score = 0
                val answers = bioQuestionEntities.mapIndexed { qIdx, (qId, correct, wrong) ->
                    val pickCorrect = when {
                        qId == bioQ3 && peerIndex != 1 -> false // 75% miss bioQ3
                        qId == bioQ5 && peerIndex >= 3 -> false // 50% miss bioQ5
                        peerIndex == 4 && qIdx == 0 -> false
                        else -> true
                    }
                    val chosen = if (pickCorrect) correct else wrong
                    val marks = if (pickCorrect) 2 else 0
                    score += marks
                    AttemptAnswerEntity(
                        attemptId = 0, // updated after insert
                        questionId = qId,
                        selectedAnswer = chosen,
                        isFlagged = false,
                        isCorrect = pickCorrect,
                        marksAwarded = marks,
                        updatedAtMillis = now - (peerIndex * 300_000L)
                    )
                }
                val maxScore = 12
                val pct = (score * 100.0) / maxScore
                val attemptId = attemptDao.insertAttempt(
                    ExamAttemptEntity(
                        examId = exam2Id,
                        studentId = peerStudentId,
                        sessionToken = "SEED-SESSION-$peerIndex",
                        startedAtMillis = now - 3_600_000L - (peerIndex * 100_000L),
                        expiresAtMillis = now - 2_400_000L,
                        submittedAtMillis = now - 2_800_000L,
                        status = AttemptStatus.SUBMITTED,
                        questionOrderJson = JsonCodec.encodeLongList(qIds),
                        optionOrderJson = JsonCodec.encodeOptionOrderMap(optOrder),
                        tabLeaveWarnings = if (peerIndex == 4) 1 else 0,
                        totalScore = score,
                        maxScore = maxScore,
                        percentage = pct,
                        grade = computeWaecGrade(pct),
                        passed = pct >= 50.0,
                        syncStatus = SyncStatus.SYNCED
                    )
                )
                attemptDao.upsertAnswers(answers.map { it.copy(attemptId = attemptId) })
            }

            // Also seed 2 attempts on Exam 1 (Mathematics) for STD003 and STD004 so teacher sees live class analytics
            val mathSeedIds = listOf(mathQ1, mathQ2, mathQ3, mathQ4, mathQ5, mathQ6, mathQ7, mathQ8)
            val mathCorrects = listOf("c / b", "6x", "6√2", "x = 2 or x = 3", "154 cm²", "True", "10", "1000")
            val mathWrongs = listOf("a / b", "5x", "8√2", "x = 1 or x = 6", "77 cm²", "False", "12", "100")

            for (idx in 2..3) {
                val sId = studentIds[idx]
                var score = 0
                val ansList = mathSeedIds.mapIndexed { qIdx, qId ->
                    val ok = (qIdx != 2 && qIdx != 7) || (idx == 2 && qIdx == 7)
                    val sel = if (ok) mathCorrects[qIdx] else mathWrongs[qIdx]
                    val m = if (ok) 2 else 0
                    score += m
                    AttemptAnswerEntity(
                        attemptId = 0,
                        questionId = qId,
                        selectedAnswer = sel,
                        isFlagged = false,
                        isCorrect = ok,
                        marksAwarded = m,
                        updatedAtMillis = now - 1_800_000L
                    )
                }
                val pct = (score * 100.0) / 16.0
                val aId = attemptDao.insertAttempt(
                    ExamAttemptEntity(
                        examId = exam1Id,
                        studentId = sId,
                        sessionToken = "SEED-MATH-$idx",
                        startedAtMillis = now - 3_000_000L,
                        expiresAtMillis = now - 1_500_000L,
                        submittedAtMillis = now - 2_000_000L,
                        status = AttemptStatus.SUBMITTED,
                        questionOrderJson = JsonCodec.encodeLongList(mathSeedIds),
                        optionOrderJson = "{}",
                        tabLeaveWarnings = 0,
                        totalScore = score,
                        maxScore = 16,
                        percentage = pct,
                        grade = computeWaecGrade(pct),
                        passed = pct >= 50.0,
                        syncStatus = SyncStatus.SYNCED
                    )
                )
                attemptDao.upsertAnswers(ansList.map { it.copy(attemptId = aId) })
            }

            // Initial Audit Log entries
            auditSyncDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = adminId,
                    actorCode = "ADM001",
                    actorRole = "ADMIN",
                    action = "SCHOOL_SEEDED",
                    details = "Initialized Emerald Heights Secondary School with 3 teachers, 20 students, 24 questions, and 3 sample CBT exams.",
                    timestampMillis = now - 7_200_000L
                )
            )
            auditSyncDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = teacher2Id,
                    actorCode = "TCH002",
                    actorRole = "TEACHER",
                    action = "RESULTS_RELEASED",
                    details = "Released JAMB CBT: Biology & Cell Structure results to SS 3 Science students.",
                    timestampMillis = now - 1_200_000L
                )
            )
        }
    }

    fun computeWaecGrade(percentage: Double): String = when {
        percentage >= 75.0 -> "A1"
        percentage >= 70.0 -> "B2"
        percentage >= 65.0 -> "B3"
        percentage >= 60.0 -> "C4"
        percentage >= 55.0 -> "C5"
        percentage >= 50.0 -> "C6"
        percentage >= 45.0 -> "D7"
        percentage >= 40.0 -> "E8"
        else -> "F9"
    }
}
