package com.example.data.repository

import com.example.data.questionBank.OfficialQuestionBankData
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory

object QuestionBank {

    val allQuestions: List<Question> by lazy {
        val official = OfficialQuestionBankData.getOfficialRawQuestions().map { it.toDomainQuestion() }
        val builtin = listOf(
            // ==========================================
            // 1. INTELLIGENCE & LOGIC (ذكاء ومنطق)
            // ==========================================
            // Junior (5-7)
            Question(
                id = "iq_j_1",
                questionText = "ما هو الرقم التالي في النمط: ١ ، ٢ ، ٣ ، ٤ ، ...؟",
                options = listOf("٥", "٦", "٧", "٣"),
                correctIndex = 0,
                explanation = "النمط يزداد بمقدار واحد في كل خطوة، بعد ٤ يأتي ٥.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "iq_j_2",
                questionText = "أي من الكائنات التالية لا يطير في الهواء؟",
                options = listOf("العصفور", "الفراشة", "السمكة", "الصقر"),
                correctIndex = 2,
                explanation = "السمكة تعيش وتسبح في الماء ولا تستطيع الطيران.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "iq_j_3",
                questionText = "إذا كان اليوم هو الأربعاء، فماذا سيكون يوم الغد؟",
                options = listOf("الخميس", "الجمعة", "الثلاثاء", "السبت"),
                correctIndex = 0,
                explanation = "يأتي يوم الخميس مباشرة بعد يوم الأربعاء في ترتيب أيام الأسبوع.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 5,
                maxAge = 9
            ),
            Question(
                id = "iq_j_4",
                questionText = "شيء له ٤ أرجل ولكنه لا يستطيع المشي إطلاقاً، ما هو؟",
                options = listOf("الكرسي أو الطاولة", "القطة", "الحصان", "السيارة"),
                correctIndex = 0,
                explanation = "الكرسي والطاولة لهما ٤ قوائم لتثبيتهما ولا يتحركان بمفردهما.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.HARD,
                minAge = 5,
                maxAge = 9
            ),

            // Young (8-10)
            Question(
                id = "iq_y_1",
                questionText = "ما هو الرقم التالي في المتتالية: ٢ ، ٤ ، ٦ ، ٨ ، ...؟",
                options = listOf("١٠", "٩", "١٢", "١٤"),
                correctIndex = 0,
                explanation = "المتتالية هي للأعداد الزوجية وتزيد بمقدار ٢ في كل مرة، لذا الرقم التالي هو ١٠.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "iq_y_2",
                questionText = "أنا أخو عمك ولست عمك، فمن أكون؟",
                options = listOf("والدك (أبوك)", "خالك", "جدك", "ابن عمك"),
                correctIndex = 0,
                explanation = "أخو العم هو إما العم الآخر أو والدك نفسه!",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "iq_y_3",
                questionText = "إذا كان عمر أحمد ٨ سنوات وعمر أخته نصف عمره، فكم سيكون عمر أخته عندما يصبح عمر أحمد ٢٠ سنة؟",
                options = listOf("١٦ سنة", "١٠ سنوات", "١٤ سنة", "١٢ سنة"),
                correctIndex = 0,
                explanation = "عمر الأخت عندما كان عمره ٨ سنوات هو ٤ سنوات (فارق ٤ سنوات ثابت). عندما يصبح عمره ٢٠ سنة، سيكون عمرها ٢٠ - ٤ = ١٦ سنة.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.HARD,
                minAge = 8,
                maxAge = 14
            ),
            Question(
                id = "iq_y_4",
                questionText = "كلما أخذت مني كَبِرتُ، وكلما وضعت فيّ صَغِرتُ، فما أنا؟",
                options = listOf("الحفرة", "البالون", "الصندوق", "الجبل"),
                correctIndex = 0,
                explanation = "الحفرة: كلما حفرت وأخذت من ترابها كَبِر حجمها، وإذا أعدت التراب صَغِرت واختفت.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 8,
                maxAge = 14
            ),

            // Intermediate & Advanced (11-17 & 18+)
            Question(
                id = "iq_a_1",
                questionText = "ما هو العدد الناقص في المتتالية: ٣ ، ٦ ، ١٢ ، ٢٤ ، ...؟",
                options = listOf("٤٨", "٣٦", "٣٠", "٥٠"),
                correctIndex = 0,
                explanation = "كل رقم يُضرب في ٢ للحصول على الرقم التالي: ٢٤ × ٢ = ٤٨.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "iq_a_2",
                questionText = "إذا كان ٥ عمال يبنون ٥ جدران في ٥ أيام، فكم يوماً يحتاج ١٠٠ عامل لبناء ١٠٠ جدار؟",
                options = listOf("٥ أيام", "١٠٠ يوم", "٢٠ يوماً", "يوم واحد"),
                correctIndex = 0,
                explanation = "معدل العامل الواحد هو بناء جدار واحد في ٥ أيام، وبالتالي ١٠٠ عامل يبنون ١٠٠ جدار في نفس المدة وهي ٥ أيام.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "iq_a_3",
                questionText = "ما هو الحد التالي في النمط: ١ ، ٤ ، ٩ ، ١٦ ، ٢٥ ، ...؟",
                options = listOf("٣٦", "٣٠", "٤٩", "٣٢"),
                correctIndex = 0,
                explanation = "هذه متتالية مربعات الأعداد (١²=١، ٢²=٤، ٣²=٩، ٤²=١٦، ٥²=٢٥)، والعدد التالي هو ٦² = ٣٦.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.HARD,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "iq_a_4",
                questionText = "أنت تشارك في سباق جري وتجاوزت العداء الذي في المركز الثاني، ما هو مركزك الآن؟",
                options = listOf("المركز الثاني", "المركز الأول", "المركز الثالث", "المركز الأخير"),
                correctIndex = 0,
                explanation = "عندما تتجاوز صاحب المركز الثاني، فإنك تحل محله وتصبح أنت في المركز الثاني، بينما يبقى المتصدر أولاً.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.HARD,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "iq_a_5",
                questionText = "إذا كان: A + B = 10 و A - B = 4، فما هي قيمة A × B؟",
                options = listOf("٢١", "٢٤", "١٦", "٢٠"),
                correctIndex = 0,
                explanation = "بجمع المعادلتين: 2A = 14 إذن A = 7، وبالتعويض B = 3. وحاصل ضربهما: 7 × 3 = 21.",
                category = QuizCategory.INTELLIGENCE,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 13,
                maxAge = 99
            ),

            // ==========================================
            // 2. ISLAMIC & RELIGION (إسلاميات ودين)
            // ==========================================
            // Junior (5-7)
            Question(
                id = "rel_j_1",
                questionText = "كم عدد أركان الإسلام؟",
                options = listOf("٥ أركان", "٣ أركان", "٦ أركان", "٤ أركان"),
                correctIndex = 0,
                explanation = "بُني الإسلام على خمس: الشهادتان، إقام الصلاة، إيتاء الزكاة، صوم رمضان، وحج البيت لمن استطاع إليه سبيلا.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "rel_j_2",
                questionText = "ما هي أول سورة في المصحف الشريف؟",
                options = listOf("سورة الفاتحة", "سورة الإخلاص", "سورة البقرة", "سورة الناس"),
                correctIndex = 0,
                explanation = "سورة الفاتحة هي أولى سور القرآن الكريم وتسمى 'أم الكتاب' و'السبع المثاني'.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "rel_j_3",
                questionText = "من هو خاتم الأنبياء والمرسلين؟",
                options = listOf("النبي محمد ﷺ", "النبي إبراهيم عليه السلام", "النبي موسى عليه السلام", "النبي عيسى عليه السلام"),
                correctIndex = 0,
                explanation = "نبينا محمد ﷺ هو خاتم الأنبياء والمرسلين رحمة للعالمين.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 9
            ),
            Question(
                id = "rel_j_4",
                questionText = "ماذا نقول قبل البدء في تناول الطعام أو الشراب؟",
                options = listOf("بسم الله", "الحمد لله", "أستغفر الله", "سبحان الله"),
                correctIndex = 0,
                explanation = "من آداب الطعام في الإسلام التسمية بقول 'بسم الله' عند البدء، والحمد لله عند الانتهاء.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 5,
                maxAge = 8
            ),

            // Young (8-10)
            Question(
                id = "rel_y_1",
                questionText = "ما هي الصلاة التي لا ركوع فيها ولا سجود؟",
                options = listOf("صلاة الجنازة", "صلاة الوتر", "صلاة الاستسقاء", "صلاة الخسوف"),
                correctIndex = 0,
                explanation = "صلاة الجنازة تتكون من أربع تكبيرات ودعاء للميت دون ركوع أو سجود.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.EASY,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "rel_y_2",
                questionText = "من هو النبي الذي ابتلعه الحوت ثم نجاه الله؟",
                options = listOf("النبي يونس عليه السلام", "النبي نوح عليه السلام", "النبي أيوب عليه السلام", "النبي يوسف عليه السلام"),
                correctIndex = 0,
                explanation = "النبي يونس عليه السلام (ذا النون) ابتلعه الحوت ودعا ربه: 'لا إله إلا أنت سبحانك إني كنت من الظالمين'.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "rel_y_3",
                questionText = "ما هي أطول سورة في القرآن الكريم؟",
                options = listOf("سورة البقرة", "سورة آل عمران", "سورة النساء", "سورة المائدة"),
                correctIndex = 0,
                explanation = "سورة البقرة هي أطول سورة وعدد آياتها ٢٨٦ آية، وفيها أعظم آية وهي آية الكرسي.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 13
            ),
            Question(
                id = "rel_y_4",
                questionText = "ما هو الشهر الهجري الذي فُرض فيه الصيام؟",
                options = listOf("شهر رمضان المبارك", "شهر شوال", "شهر رجب", "شهر ذو الحجة"),
                correctIndex = 0,
                explanation = "شهر رمضان هو الشهر التاسع هجرياً، وفيه نزل القرآن وفُرض الصوم.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.EASY,
                minAge = 8,
                maxAge = 13
            ),

            // Intermediate & Advanced (11+)
            Question(
                id = "rel_a_1",
                questionText = "من هو الصحابي الجليل الذي لُقّب بـ 'ذي النورين'؟",
                options = listOf("عثمان بن عفان رضي الله عنه", "علي بن أبي طالب رضي الله عنه", "أبو بكر الصديق رضي الله عنه", "عمر بن الخطاب رضي الله عنه"),
                correctIndex = 0,
                explanation = "لُقّب عثمان بن عفان بذي النورين لزواجه من ابنتي النبي ﷺ: رقية ثم أم كلثوم بعد وفاتها.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "rel_a_2",
                questionText = "ما هي السورة التي تعدل ثلث القرآن الكريم في الأجر؟",
                options = listOf("سورة الإخلاص", "سورة الكافرون", "سورة الملك", "سورة يس"),
                correctIndex = 0,
                explanation = "سورة الإخلاص (قل هو الله أحد) تعدل ثلث القرآن لاشتمالها على توحيد الله وتنزيهه.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "rel_a_3",
                questionText = "كم عدد أجزاء القرآن الكريم وسوره؟",
                options = listOf("٣٠ جزءاً و ١١٤ سورة", "٣٠ جزءاً و ١٢٠ سورة", "٢٥ جزءاً و ١١٤ سورة", "٣٠ جزءاً و ١١٠ سور"),
                correctIndex = 0,
                explanation = "القرآن الكريم يتألف من ٣٠ جزءاً مقسمة إلى ١١٤ سورة كريمة.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "rel_a_4",
                questionText = "ما هي السورة التي لا تبدأ بـ 'بسم الله الرحمن الرحيم'؟",
                options = listOf("سورة التوبة (براءة)", "سورة الأنفال", "سورة النمل", "سورة يونس"),
                correctIndex = 0,
                explanation = "سورة التوبة هي السورة الوحيدة التي لا تبدأ بالبسملة، بينما سورة النمل تحتوي على بسملتين.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.HARD,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "rel_a_5",
                questionText = "في أي عام هجري وقعت غزوة بدر الكبرى؟",
                options = listOf("في السنة الثانية للهجرة (٢ هـ)", "في السنة الثالثة للهجرة (٣ هـ)", "في السنة الخامسة للهجرة (٥ هـ)", "في السنة الأولى للهجرة (١ هـ)"),
                correctIndex = 0,
                explanation = "وقعت غزوة بدر الكبرى في ١٧ رمضان من السنة الثانية للهجرة النبوية وسماها القرآن 'يوم الفرقان'.",
                category = QuizCategory.RELIGION,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 13,
                maxAge = 99
            ),

            // ==========================================
            // 3. MATHEMATICS (رياضيات وحساب)
            // ==========================================
            // Junior (5-7)
            Question(
                id = "math_j_1",
                questionText = "ما هو ناتج: ٣ + ٤ = ؟",
                options = listOf("٧", "٦", "٨", "٩"),
                correctIndex = 0,
                explanation = "عند إضافة ٤ إلى ٣ يكون المجموع ٧.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "math_j_2",
                questionText = "مع سلمى ٥ تفاحات، أكلت منها ٢، كم تفاحة بقيت معها؟",
                options = listOf("٣ تفاحات", "٢ تفاحتان", "٤ تفاحات", "تفاحة واحدة"),
                correctIndex = 0,
                explanation = "٥ - ٢ = ٣ تفاحات.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "math_j_3",
                questionText = "كم عدد أضلاع المثلث؟",
                options = listOf("٣ أضلاع", "٤ أضلاع", "٥ أضلاع", "ضلعان"),
                correctIndex = 0,
                explanation = "المثلث شكل هندسي مغلق يحتوي على ٣ أضلاع و٣ زوايا.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "math_j_4",
                questionText = "ما هو ناتج: ٥ + ٥ + ٥ = ؟",
                options = listOf("١٥", "١٠", "٢٠", "١٢"),
                correctIndex = 0,
                explanation = "٥ + ٥ = ١٠، و ١٠ + ٥ = ١٥ (أو ٥ × ٣ = ١٥).",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.HARD,
                minAge = 5,
                maxAge = 9
            ),

            // Young (8-10)
            Question(
                id = "math_y_1",
                questionText = "ما هو ناتج: ٧ × ٨ = ؟",
                options = listOf("٥٦", "٥٤", "٤٨", "٦٤"),
                correctIndex = 0,
                explanation = "حاصل ضرب ٧ في ٨ من جدول الضرب يساوي ٥٦.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.EASY,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "math_y_2",
                questionText = "ما هو ناتج قسمة ٤٨ ÷ ٦ = ؟",
                options = listOf("٨", "٧", "٩", "٦"),
                correctIndex = 0,
                explanation = "٤٨ مقسومة على ٦ تساوي ٨ لأن ٦ × ٨ = ٤٨.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "math_y_3",
                questionText = "كم دقيقة توجد في ساعتين ونصف؟",
                options = listOf("١٥٠ دقيقة", "١٢٠ دقيقة", "١٤٠ دقيقة", "١٦٠ دقيقة"),
                correctIndex = 0,
                explanation = "الساعة الواحدة = ٦٠ دقيقة، فساعتان = ١٢٠ دقيقة، ونصف ساعة = ٣٠ دقيقة. المجموع = ١٢٠ + ٣٠ = ١٥٠ دقيقة.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.HARD,
                minAge = 8,
                maxAge = 13
            ),
            Question(
                id = "math_y_4",
                questionText = "مربع طول ضلعه ٦ سم، ما هي مساحته؟",
                options = listOf("٣٦ سم²", "٢٤ سم²", "١٢ سم²", "٣٠ سم²"),
                correctIndex = 0,
                explanation = "مساحة المربع = طول الضلع × نفسه = ٦ × ٦ = ٣٦ سم مربع.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 8,
                maxAge = 13
            ),

            // Advanced (11+)
            Question(
                id = "math_a_1",
                questionText = "ما هو أصغر عدد أولي زوجي؟",
                options = listOf("العدد ٢", "العدد ٠", "العدد ٤", "العدد ١"),
                correctIndex = 0,
                explanation = "العدد ٢ هو العدد الزوجي الوحيد الذي يعتبر أولياً لأنه لا يقبل القسمة إلا على ١ وعلى نفسه.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "math_a_2",
                questionText = "ما هو ناتج العملية الحسابية: ١٠ + ٢ × ٥ = ؟",
                options = listOf("٢٠", "٦٠", "٢٥", "١٧"),
                correctIndex = 0,
                explanation = "حسب ترتيب العمليات الرياضية (الأولوية للضرب أولاً): ٢ × ٥ = ١٠، ثم ١٠ + ١٠ = ٢٠.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "math_a_3",
                questionText = "ما هي النسبة المئوية لـ ٢٥ من أصل ٢٠٠؟",
                options = listOf("١٢.٥٪", "٢٥٪", "٥٠٪", "١٠٪"),
                correctIndex = 0,
                explanation = "(٢٥ ÷ ٢٠٠) × ١٠٠ = ٠.١٢٥ × ١٠٠ = ١٢.٥٪.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.HARD,
                minAge = 12,
                maxAge = 99
            ),
            Question(
                id = "math_a_4",
                questionText = "مجموع زوايا أي مثلث في الهندسة الإقليدية يساوي:",
                options = listOf("١٨٠ درجة", "٣٦٠ درجة", "٩٠ درجة", "٢٧٠ درجة"),
                correctIndex = 0,
                explanation = "مجموع قياسات الزوايا الداخلية لأي مثلث مسطح يساوي دائماً ١٨٠ درجة.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "math_a_5",
                questionText = "إذا كان لوغاريثم log₁₀(1000) = x ، فما هي قيمة x؟",
                options = listOf("٣", "١٠", "١٠٠", "١"),
                correctIndex = 0,
                explanation = "١٠³ = ١٠٠٠، وبالتالي اللوغاريتم للأساس ١٠ يساوي ٣.",
                category = QuizCategory.MATH,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 14,
                maxAge = 99
            ),

            // ==========================================
            // 4. SCIENCE (علوم واكتشافات)
            // ==========================================
            // Junior (5-7)
            Question(
                id = "sci_j_1",
                questionText = "أي كوكب نعيش عليه؟",
                options = listOf("كوكب الأرض", "كوكب المريخ", "كوكب المشتري", "القمر"),
                correctIndex = 0,
                explanation = "نحن نعيش على كوكب الأرض، وهو الكوكب الوحيد المعروف بوجود حياة عليه وفيه ماء وهواء.",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "sci_j_2",
                questionText = "ما هو العضو الذي نستخدمه في جسمنا للرؤية؟",
                options = listOf("العين", "الأذن", "الأنف", "اللسان"),
                correctIndex = 0,
                explanation = "العين هي عضو حاسة البصر التي تمكننا من رؤية الأشياء والألوان.",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "sci_j_3",
                questionText = "ماذا تحتاج النباتات الخضراء لتنمو وتصنع غذاءها؟",
                options = listOf("ضوء الشمس والماء والهواء", "الحلوى والعصير", "الظلام التام", "الحديد فقط"),
                correctIndex = 0,
                explanation = "تقوم النباتات بعملية البناء الضوئي باستخدام ضوء الشمس والماء وثاني أكسيد الكربون.",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 5,
                maxAge = 9
            ),

            // Young (8-10)
            Question(
                id = "sci_y_1",
                questionText = "ما هو أكبر كوكب في مجموعتنا الشمسية؟",
                options = listOf("كوكب المشتري", "كوكب زحل", "كوكب الأرض", "كوكب نبتون"),
                correctIndex = 0,
                explanation = "المشتري هو أضخم كواكب المجموعة الشمسية وحجمه يتسع لأكثر من ١٣٠٠ كوكب بحجم الأرض!",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "sci_y_2",
                questionText = "ما هي الحالات الثلاث الرئيسية للمادة في الطبيعة؟",
                options = listOf("الصلبة والسائلة والغازية", "الباردة والدافئة والساخنة", "الخفيفة والثقيلة والمتوسطة", "الهواء والتراب والماء"),
                correctIndex = 0,
                explanation = "المادة توجد في ثلاث حالات رئيسية: الصلبة (كالجليد)، السائلة (كالماء)، والغازية (كبخار الماء).",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "sci_y_3",
                questionText = "ما هو الغاز الذي تتنفسه الكائنات الحية للبقاء على قيد الحياة؟",
                options = listOf("الأكسجين", "ثاني أكسيد الكربون", "النيتروجين", "الهيليوم"),
                correctIndex = 0,
                explanation = "الأكسجين هو الغاز الضروري لتنفس الإنسان والحيوانات لإنتاج الطاقة في الخلايا.",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 13
            ),

            // Advanced (11+)
            Question(
                id = "sci_a_1",
                questionText = "ما هو الرمز الكيميائي لعنصر الحديد في الجدول الدوري؟",
                options = listOf("Fe", "Au", "Ag", "Ir"),
                correctIndex = 0,
                explanation = "الرمز Fe مشتق من الكلمة اللاتينية للحديد (Ferrum).",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "sci_a_2",
                questionText = "ما هي الوحدة البنائية والوظيفية الأساسية في جميع الكائنات الحية؟",
                options = listOf("الخلية", "الذرة", "النسيج", "العضو"),
                correctIndex = 0,
                explanation = "الخلية هي أصغر وحدة حية قادرة على القيام بجميع وظائف الحياة الأساسية.",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "sci_a_3",
                questionText = "ما هي سرعة الضوء التقريبية في الفراغ؟",
                options = listOf("٣٠٠ ألف كيلومتر في الثانية", "١٥٠ ألف كيلومتر في الثانية", "مليون كيلومتر في الساعة", "٣٠ ألف متر في الثانية"),
                correctIndex = 0,
                explanation = "تبلغ سرعة الضوء في الفراغ حوالي 299,792,458 متر/ثانية (أي قرابة ٣٠٠,٠٠٠ كم/ث).",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.HARD,
                minAge = 12,
                maxAge = 99
            ),
            Question(
                id = "sci_a_4",
                questionText = "ما هو الجزء المسؤول عن إنتاج الطاقة (مصانع الطاقة) داخل الخلية الحية؟",
                options = listOf("الميتوكوندريا", "النواة", "الريبوسوم", "الغشاء البلازمي"),
                correctIndex = 0,
                explanation = "الميتوكوندريا (Mitochondria) هي العضيات المسؤولة عن تحويل الغذاء إلى طاقة (ATP) عبر التنفس الخلوي.",
                category = QuizCategory.SCIENCE,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 14,
                maxAge = 99
            ),

            // ==========================================
            // 5. GENERAL KNOWLEDGE (معلومات عامة)
            // ==========================================
            // Junior (5-7)
            Question(
                id = "gen_j_1",
                questionText = "كم يوماً في الأسبوع؟",
                options = listOf("٧ أيام", "٥ أيام", "٦ أيام", "٨ أيام"),
                correctIndex = 0,
                explanation = "الأسبوع يتكون من ٧ أيام: السبت، الأحد، الاثنين، الثلاثاء، الأربعاء، الخميس، الجمعة.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "gen_j_2",
                questionText = "ما هو الحيوان الذي يُلقّب بـ 'ملك الغابة'؟",
                options = listOf("الأسد", "النمر", "الفيل", "الزرافة"),
                correctIndex = 0,
                explanation = "الأسد يُلقب بملك الغابة لقوته وشجاعته وهيبته بين الحيوانات.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),
            Question(
                id = "gen_j_3",
                questionText = "ما هو لون حليب الأبقار الطبيعي؟",
                options = listOf("أبيض", "أصفر", "أزرق", "وردي"),
                correctIndex = 0,
                explanation = "الحليب لونه أبيض وهو غني بالكالسيوم والبروتينات لبناء العظام.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 8
            ),

            // Young (8-10)
            Question(
                id = "gen_y_1",
                questionText = "ما هو أسرع حيوان بري يركض على اليابسة في العالم؟",
                options = listOf("الفهد الصياد (الشيتا)", "الغزال", "الحصان العربي", "الأسد"),
                correctIndex = 0,
                explanation = "الفهد الصياد يمكنه الوصول لسرعة تصل إلى ١١٠-١٢٠ كم/ساعة في ثوانٍ معدودة.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.EASY,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "gen_y_2",
                questionText = "كم عدد شهور السنة الميلادية أو الهجرية؟",
                options = listOf("١٢ شهراً", "١٠ شهور", "١٤ شهراً", "٦ شهور"),
                correctIndex = 0,
                explanation = "السنة الكاملة تحتوي على ١٢ شهراً: ﴿إِنَّ عِدَّةَ الشُّهُورِ عِندَ اللَّهِ اثْنَا عَشَرَ شَهْرًا﴾.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.EASY,
                minAge = 8,
                maxAge = 12
            ),
            Question(
                id = "gen_y_3",
                questionText = "ما هو أضخم حيوان حي على وجه كوكب الأرض؟",
                options = listOf("الحوت الأزرق", "الفيل الأفريقي", "سمك القرش الأبيض", "الديناصور"),
                correctIndex = 0,
                explanation = "الحوت الأزرق هو أكبر كائن حي معروف، ويصل طوله لأكثر من ٣٠ متراً ووزنه يفوق ١٥٠ طناً.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 13
            ),

            // Advanced (11+)
            Question(
                id = "gen_a_1",
                questionText = "من هو مخترع المصباح الكهربائي التجاري الشهير؟",
                options = listOf("توماس إديسون", "ألكسندر غراهام بيل", "نيكولا تسلا", "ألبرت أينشتاين"),
                correctIndex = 0,
                explanation = "طور توماس إديسون المصباح الكهربائي المتوهج القابل للاستخدام العملي في عام ١٨٧٩.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "gen_a_2",
                questionText = "ما هو المعدن السائل الوحيد في درجة حرارة الغرفة العادية؟",
                options = listOf("الزئبق", "الرصاص", "الألمنيوم", "الذهب"),
                correctIndex = 0,
                explanation = "الزئبق (Hg) هو الفلز الوحيد الذي يبقى في الحالة السائلة تحت الضغط والحرارة القياسيين.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "gen_a_3",
                questionText = "ما هو أعمق خندق مائي في محيطات العالم؟",
                options = listOf("خندق ماريانا", "خندق بويرتوريكو", "خندق جاوة", "خندق تونغا"),
                correctIndex = 0,
                explanation = "خندق ماريانا في المحيط الهادئ يصل عمقه إلى نحو ١١,٠٠٠ متر تحت سطح البحر.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.HARD,
                minAge = 12,
                maxAge = 99
            ),
            Question(
                id = "gen_a_4",
                questionText = "في أي عام تم إطلاق شبكة الويب العالمية (World Wide Web) للعامة؟",
                options = listOf("١٩٩١ م", "١٩٨٠ م", "٢٠٠٠ م", "١٩٧٥ م"),
                correctIndex = 0,
                explanation = "أتاح السير تيم بيرنرز لي شبكة الويب العالمية (WWW) للجمهور في أغسطس عام ١٩٩١.",
                category = QuizCategory.GENERAL,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 14,
                maxAge = 99
            ),

            // ==========================================
            // 6. HISTORY (تاريخ وحضارات)
            // ==========================================
            // Young & Junior (7-11)
            Question(
                id = "his_y_1",
                questionText = "ما هي الحضارة القديمة المشهورة ببناء الأهرامات وأبو الهول؟",
                options = listOf("الحضارة المصرية القديمة (الفراعنة)", "الحضارة الرومانية", "الحضارة الصينية", "الحضارة اليونانية"),
                correctIndex = 0,
                explanation = "بنى قدماء المصريين الأهرامات العظيمة في الجيزة مثل هرم خوفو وخفرع ومنقرع.",
                category = QuizCategory.HISTORY,
                difficulty = DifficultyLevel.EASY,
                minAge = 7,
                maxAge = 12
            ),
            Question(
                id = "his_y_2",
                questionText = "من هو القائد الإسلامي الفاتح الذي حرر مدينة القدس في معركة حطين؟",
                options = listOf("صلاح الدين الأيوبي", "سيف الدين قطز", "طارق بن زياد", "خالد بن الوليد"),
                correctIndex = 0,
                explanation = "حرر الناصر صلاح الدين الأيوبي بيت المقدس عام ٥٨٣ هـ (١١٨٧ م) بعد انتصاره في معركة حطين.",
                category = QuizCategory.HISTORY,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 13
            ),

            // Advanced (11+)
            Question(
                id = "his_a_1",
                questionText = "من هو العالم المسلم الملقب بـ 'أبو الطب' ومؤلف كتاب 'القانون في الطب'؟",
                options = listOf("ابن سينا", "الرازي", "ابن الهيثم", "ابن النفيس"),
                correctIndex = 0,
                explanation = "ابن سينا (أفيسينا) كان فيلسوفاً وطبيباً عظيماً وظل كتابه 'القانون في الطب' مرجعاً رئيسياً لقرون.",
                category = QuizCategory.HISTORY,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "his_a_2",
                questionText = "من هو مكتشف الدورة الدموية الصغرى من علماء المسلمين؟",
                options = listOf("ابن النفيس", "ابن سينا", "جابر بن حيان", "الخوارزمي"),
                correctIndex = 0,
                explanation = "الطبيب العربي المسلم ابن النفيس الدمشقي هو أول من وصف الدورة الدموية الصغرى بدقة بالغة.",
                category = QuizCategory.HISTORY,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "his_a_3",
                questionText = "في أي عام سقطت الأندلس (سقوط غرناطة آخر معاقل المسلمين)؟",
                options = listOf("١٤٩٢ م", "١٢٥٨ م", "١٥١٧ م", "١٣٨٩ م"),
                correctIndex = 0,
                explanation = "سقطت مملكة غرناطة عام ١٤٩٢ م مسدلة الستار على قرابة ثمانية قرون من الحكم الإسلامي في الأندلس.",
                category = QuizCategory.HISTORY,
                difficulty = DifficultyLevel.HARD,
                minAge = 13,
                maxAge = 99
            ),
            Question(
                id = "his_a_4",
                questionText = "من هو مؤسس علم الاجتماع ومؤلف كتاب 'المقدمة' الشهير؟",
                options = listOf("عبد الرحمن ابن خلدون", "ابن رشد", "الفارابي", "الغزالي"),
                correctIndex = 0,
                explanation = "يُعد ابن خلدون (١٣٣٢ - ١٤٠٦ م) المؤسس الفعلي لعلم الاجتماع وفلسفة التاريخ.",
                category = QuizCategory.HISTORY,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 14,
                maxAge = 99
            ),

            // ==========================================
            // 7. GEOGRAPHY (جغرافيا وعواصم)
            // ==========================================
            // Junior & Young (6-11)
            Question(
                id = "geo_y_1",
                questionText = "ما هي عاصمة المملكة العربية السعودية؟",
                options = listOf("الرياض", "جدة", "الدمام", "مكة المكرمة"),
                correctIndex = 0,
                explanation = "الرياض هي العاصمة الإدارية والسياسية للمملكة العربية السعودية.",
                category = QuizCategory.GEOGRAPHY,
                difficulty = DifficultyLevel.EASY,
                minAge = 6,
                maxAge = 11
            ),
            Question(
                id = "geo_y_2",
                questionText = "ما هو أطول نهر في العالم؟",
                options = listOf("نهر النيل", "نهر الأمازون", "نهر الفرات", "نهر الميسيسيبي"),
                correctIndex = 0,
                explanation = "نهر النيل في قارة أفريقيا هو أطول نهر بطول يقارب ٦,٦٥٠ كم ويمر في عدة دول عربية كـمصر والسودان.",
                category = QuizCategory.GEOGRAPHY,
                difficulty = DifficultyLevel.EASY,
                minAge = 7,
                maxAge = 12
            ),
            Question(
                id = "geo_y_3",
                questionText = "ما هي أكبر قارة في العالم من حيث المساحة وعدد السكان؟",
                options = listOf("قارة آسيا", "قارة أفريقيا", "قارة أوروبا", "قارة أمريكا الشمالية"),
                correctIndex = 0,
                explanation = "قارة آسيا هي الأكبر مساحة وتشكل نحو ٣٠٪ من مساحة اليابسة وتضم أكثر من نصف سكان العالم.",
                category = QuizCategory.GEOGRAPHY,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 8,
                maxAge = 13
            ),

            // Advanced (11+)
            Question(
                id = "geo_a_1",
                questionText = "ما هي عاصمة دولة اليابان؟",
                options = listOf("طوكيو", "كيوتو", "أوساكا", "سيول"),
                correctIndex = 0,
                explanation = "طوكيو هي عاصمة اليابان وتعد من أكبر التجمعات الحضرية في العالم.",
                category = QuizCategory.GEOGRAPHY,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "geo_a_2",
                questionText = "ما هو أعلى جبل وقمة في العالم فوق مستوى سطح البحر؟",
                options = listOf("قمة إفرست في جبال الهيمالايا", "قمة كليمنجارو", "قمة مون بلان", "جبل توبقال"),
                correctIndex = 0,
                explanation = "قمة إفرست يبلغ ارتفاعها ٨,٨٤٨ متراً وتقع على الحدود بين نيبال والصين.",
                category = QuizCategory.GEOGRAPHY,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "geo_a_3",
                questionText = "ما هو المضيق المائي الذي يفصل بين قارة آسيا وقارة أمريكا الشمالية؟",
                options = listOf("مضيق بيرنغ", "مضيق جبل طارق", "مضيق هرمز", "مضيق البوسفور"),
                correctIndex = 0,
                explanation = "مضيق بيرنغ يربط بين بحر بيرنغ والمحيط المتجمد الشمالي ويفصل روسيا عن ألاسكا.",
                category = QuizCategory.GEOGRAPHY,
                difficulty = DifficultyLevel.HARD,
                minAge = 12,
                maxAge = 99
            ),
            Question(
                id = "geo_a_4",
                questionText = "ما هي الدولة الحبيسة (غير الساحلية) الأكبر مساحة في العالم؟",
                options = listOf("كازاخستان", "منغوليا", "سويسرا", "تشاد"),
                correctIndex = 0,
                explanation = "كازاخستان هي أكبر دولة غير ساحلية في العالم بمساحة تفوق ٢.٧ مليون كم مربع.",
                category = QuizCategory.GEOGRAPHY,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 14,
                maxAge = 99
            ),

            // ==========================================
            // 8. ARABIC LANGUAGE (لغة عربية وأدب)
            // ==========================================
            // Junior & Young (5-10)
            Question(
                id = "ara_j_1",
                questionText = "ما هو جمع كلمة 'قلم'؟",
                options = listOf("أقلام", "قلمات", "قلمان", "مقالم"),
                correctIndex = 0,
                explanation = "جمع التكسير لكلمة قلم هو 'أقلام'.",
                category = QuizCategory.ARABIC_LANG,
                difficulty = DifficultyLevel.EASY,
                minAge = 5,
                maxAge = 9
            ),
            Question(
                id = "ara_y_1",
                questionText = "ما هو مضاد (عكس) كلمة 'الصدق'؟",
                options = listOf("الكذب", "الأمانة", "الخوف", "الظلم"),
                correctIndex = 0,
                explanation = "الكذب هو نقيض ومضاد الصدق، والصدق يهدي إلى البر.",
                category = QuizCategory.ARABIC_LANG,
                difficulty = DifficultyLevel.EASY,
                minAge = 7,
                maxAge = 12
            ),
            Question(
                id = "ara_y_2",
                questionText = "كم عدد حروف الهجاء في اللغة العربية (لغة الضاد)؟",
                options = listOf("٢٨ حرفاً", "٢٦ حرفاً", "٣٠ حرفاً", "٢٤ حرفاً"),
                correctIndex = 0,
                explanation = "الأبجدية العربية تتكون من ٢٨ حرفاً أصيلاً تبدأ بالألف وتنتهي بالياء.",
                category = QuizCategory.ARABIC_LANG,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 7,
                maxAge = 12
            ),

            // Advanced (11+)
            Question(
                id = "ara_a_1",
                questionText = "ما هو اللقب الشهير للغة العربية الفصحى؟",
                options = listOf("لغة الضاد", "لغة القاف", "لغة البيان", "لغة النور"),
                correctIndex = 0,
                explanation = "سُميت لغة الضاد لأن حرف الضاد يكاد يكون فريداً في نطق ومخارج اللغة العربية.",
                category = QuizCategory.ARABIC_LANG,
                difficulty = DifficultyLevel.EASY,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "ara_a_2",
                questionText = "في جملة 'كتبَ الطالبُ الدرسَ'، ما هو إعراب كلمة 'الدرسَ'؟",
                options = listOf("مفعول به منصوب بالفتحة", "فاعل مرفوع بالضمة", "مبتدأ مرفوع", "مضاف إليه مجرور"),
                correctIndex = 0,
                explanation = "الدرس هو الشيء الذي وقع عليه فعل الفاعل (الكتابة)، لذا يعرب مفعولاً به منصوباً.",
                category = QuizCategory.ARABIC_LANG,
                difficulty = DifficultyLevel.MEDIUM,
                minAge = 11,
                maxAge = 99
            ),
            Question(
                id = "ara_a_3",
                questionText = "من هو الشاعر الملقب بـ 'أمير الشعراء' في العصر الحديث؟",
                options = listOf("أحمد شوقي", "حافظ إبراهيم", "المتنبي", "محمود سامي البارودي"),
                correctIndex = 0,
                explanation = "بويع الشاعر المصري أحمد شوقي بلقب أمير الشعراء عام ١٩٢٧ م تقديراً لمكانته الشعرية.",
                category = QuizCategory.ARABIC_LANG,
                difficulty = DifficultyLevel.HARD,
                minAge = 12,
                maxAge = 99
            ),
            Question(
                id = "ara_a_4",
                questionText = "ما هو المعنى الدقيق لكلمة 'العَسْجَد' في معاجم لسان العرب؟",
                options = listOf("الذهب", "الفضة", "اللؤلؤ", "الياقوت"),
                correctIndex = 0,
                explanation = "العسجد هو اسم من أسماء الذهب والجوهر النفيس في تراث اللغة العربية.",
                category = QuizCategory.ARABIC_LANG,
                difficulty = DifficultyLevel.GENIUS,
                minAge = 14,
                maxAge = 99
            )
        )
        official + builtin
    }

    /**
     * Filters candidate questions according to:
     * - User Age suitability (minAge <= userAge <= maxAge)
     * - Category (or mixed if COMPREHENSIVE)
     * - Difficulty level
     * - Excluded (already asked in this session) question IDs
     */
    fun getCandidateQuestions(
        userAge: Int,
        category: QuizCategory,
        targetDifficulty: DifficultyLevel,
        excludedIds: Set<String>
    ): List<Question> {
        val pool = allQuestions.filter { q ->
            !excludedIds.contains(q.id) &&
                    (userAge in q.minAge..q.maxAge || (q.minAge <= userAge && userAge >= 18))
        }

        val categoryFiltered = if (category == QuizCategory.COMPREHENSIVE) {
            pool
        } else {
            pool.filter { it.category == category }
        }

        // Try exact difficulty match first
        val exactMatch = categoryFiltered.filter { it.difficulty == targetDifficulty }
        if (exactMatch.isNotEmpty()) {
            return exactMatch
        }

        // Fallback: nearby difficulty or any age-suitable questions in this category
        return categoryFiltered.ifEmpty { pool }
    }

    val defaultAchievements = listOf(
        com.example.data.local.AchievementEntity(
            id = "first_quiz",
            title = "الخطوة الأولى",
            description = "أكمل أول اختبار ذكاء بنجاح",
            iconEmoji = "🐣",
            pointsReward = 50
        ),
        com.example.data.local.AchievementEntity(
            id = "perfect_score",
            title = "العلامة الكاملة",
            description = "أجب على جميع أسئلة الاختبار بشكل صحيح",
            iconEmoji = "💯",
            pointsReward = 150
        ),
        com.example.data.local.AchievementEntity(
            id = "speed_demon",
            title = "سرعة البرق",
            description = "اجمع أكثر من ٥٠ نقطة مكافأة سرعة في اختبار واحد",
            iconEmoji = "⚡",
            pointsReward = 100
        ),
        com.example.data.local.AchievementEntity(
            id = "streak_3",
            title = "شعلة الحماس",
            description = "حافظ على سلسلة تحديات لمدة ٣ أيام متتالية",
            iconEmoji = "🔥",
            pointsReward = 200
        ),
        com.example.data.local.AchievementEntity(
            id = "daily_master",
            title = "بطل التحدي اليومي",
            description = "أكمل التحدي اليومي المخصص لعمرك",
            iconEmoji = "🏆",
            pointsReward = 100
        ),
        com.example.data.local.AchievementEntity(
            id = "genius_level",
            title = "العقل المفكر",
            description = "وصلت إلى مستوى الصعوبة 'للعباقرة' أثناء الاختبار التكيفي",
            iconEmoji = "🧠",
            pointsReward = 120
        ),
        com.example.data.local.AchievementEntity(
            id = "scholar_1000",
            title = "خزانة المعرفة",
            description = "اجمع أكثر من ١٠٠٠ نقطة إجمالية",
            iconEmoji = "⭐",
            pointsReward = 300
        ),
        com.example.data.local.AchievementEntity(
            id = "ten_correct",
            title = "بداية الإتقان",
            description = "أجب إجابة صحيحة عن ١٠ أسئلة",
            iconEmoji = "✅",
            pointsReward = 60
        ),
        com.example.data.local.AchievementEntity(
            id = "hundred_correct",
            title = "الموسوعة الحية",
            description = "أجب إجابة صحيحة عن ١٠٠ سؤال",
            iconEmoji = "📚",
            pointsReward = 250
        ),
        com.example.data.local.AchievementEntity(
            id = "accuracy_90",
            title = "قناص الدقة",
            description = "حقق دقة ٩٠٪ أو أعلى في اختبار كامل",
            iconEmoji = "🎯",
            pointsReward = 120
        ),
        com.example.data.local.AchievementEntity(
            id = "first_record",
            title = "محطم الأرقام",
            description = "سجّل رقماً قياسياً شخصياً جديداً",
            iconEmoji = "📈",
            pointsReward = 80
        ),
        com.example.data.local.AchievementEntity(
            id = "daily_7",
            title = "بطل الأسبوع",
            description = "أكمل ٧ تحديات يومية",
            iconEmoji = "🗓️",
            pointsReward = 300
        ),
        com.example.data.local.AchievementEntity(
            id = "last_second_hero",
            title = "منقذ الثانية الأخيرة",
            description = "أجب إجابة صحيحة في آخر ٣ ثوانٍ من العداد",
            iconEmoji = "⏱️",
            pointsReward = 100
        ),
        com.example.data.local.AchievementEntity(
            id = "boss_slayer",
            title = "قاهر الزعماء",
            description = "انتصر في معركة العقل (تحدي الزعيم)",
            iconEmoji = "🐉",
            pointsReward = 250
        ),
        com.example.data.local.AchievementEntity(
            id = "pro_tier",
            title = "مستوى المحترف",
            description = "ارتقِ إلى المستوى ٥ (المحترف) بدقة وخبرة عالية",
            iconEmoji = "🏅",
            pointsReward = 200
        ),
        com.example.data.local.AchievementEntity(
            id = "elite_league",
            title = "نخبة العقول",
            description = "تأهّل إلى دوري النخبة التنافسي",
            iconEmoji = "👑",
            pointsReward = 500
        )
    )
}
