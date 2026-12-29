package com.example.model

enum class ProvinceOption(
    val code: String,
    val nameEn: String,
    val nameUr: String,
    val boardName: String,
    val examAuthority: String,
    val isPrimaryFocus: Boolean,
) {
    KP(
        code = "KP",
        nameEn = "Khyber Pakhtunkhwa",
        nameUr = "خیبر پختونخوا",
        boardName = "KPTBB (Peshawar)",
        examAuthority = "ETEA / KPPSC",
        isPrimaryFocus = true,
    ),
    PUNJAB(
        code = "PUNJAB",
        nameEn = "Punjab",
        nameUr = "پنجاب",
        boardName = "PCTB (Lahore)",
        examAuthority = "PPSC",
        isPrimaryFocus = false,
    ),
    SINDH(
        code = "SINDH",
        nameEn = "Sindh",
        nameUr = "سندھ",
        boardName = "STBB (Jamshoro)",
        examAuthority = "SPSC / STS",
        isPrimaryFocus = false,
    ),
    BALOCHISTAN(
        code = "BALOCHISTAN",
        nameEn = "Balochistan",
        nameUr = "بلوچستان",
        boardName = "BTBB (Quetta)",
        examAuthority = "BPSC",
        isPrimaryFocus = false,
    ),
    FEDERAL(
        code = "FEDERAL",
        nameEn = "Federal / Islamabad",
        nameUr = "وفاقی / اسلام آباد",
        boardName = "FBISE / NBF",
        examAuthority = "FPSC",
        isPrimaryFocus = false,
    ),
    AJK(
        code = "AJK",
        nameEn = "Azad Kashmir",
        nameUr = "آزاد کشمیر",
        boardName = "AJK Text Board",
        examAuthority = "AJKPSC / NTS",
        isPrimaryFocus = false,
    ),
    GB(
        code = "GB",
        nameEn = "Gilgit-Baltistan",
        nameUr = "گلگت بلتستان",
        boardName = "GB Education Board",
        examAuthority = "FPSC / GB",
        isPrimaryFocus = false,
    );

    companion object {
        fun fromCode(code: String): ProvinceOption =
            entries.firstOrNull { it.code == code } ?: KP
    }
}

data class SyllabusWeight(
    val topic: String,
    val percentage: Int,
)

enum class TeacherPostOption(
    val code: String,
    val shortTitle: String,
    val fullTitleEn: String,
    val titleUr: String,
    val bps: String,
    val focusGrades: String,
    val syllabusBreakdown: List<SyllabusWeight>,
    val keySubjects: List<String>,
) {
    PST(
        code = "PST",
        shortTitle = "PST",
        fullTitleEn = "Primary School Teacher",
        titleUr = "پرائمری اسکول ٹیچر",
        bps = "BPS-12",
        focusGrades = "Class 1 – 8 (KPTBB)",
        syllabusBreakdown = listOf(
            SyllabusWeight("English (Grammar & Comprehension)", 20),
            SyllabusWeight("General Science", 15),
            SyllabusWeight("Mathematics", 15),
            SyllabusWeight("Urdu", 15),
            SyllabusWeight("Pedagogy & Teaching Skills", 15),
            SyllabusWeight("Islamiat & Pak Studies / GK", 20),
        ),
        keySubjects = listOf("English", "Mathematics", "General Science", "Urdu", "Islamiat", "Pedagogy"),
    ),
    CT(
        code = "CT",
        shortTitle = "CT",
        fullTitleEn = "Certified Teacher",
        titleUr = "سرٹیفائیڈ ٹیچر",
        bps = "BPS-15",
        focusGrades = "Class 6 – 10 (KPTBB)",
        syllabusBreakdown = listOf(
            SyllabusWeight("Pedagogy & Classroom Management", 25),
            SyllabusWeight("English", 20),
            SyllabusWeight("Mathematics", 15),
            SyllabusWeight("General Science", 15),
            SyllabusWeight("Urdu & Social Studies", 15),
            SyllabusWeight("Islamiat & General Knowledge", 10),
        ),
        keySubjects = listOf("Pedagogy", "English", "Mathematics", "General Science", "Urdu", "Social Studies"),
    ),
    AT(
        code = "AT",
        shortTitle = "AT",
        fullTitleEn = "Arabic Teacher",
        titleUr = "عربی ٹیچر",
        bps = "BPS-15",
        focusGrades = "Class 6 – 10 Arabic & Islamiat",
        syllabusBreakdown = listOf(
            SyllabusWeight("Arabic Grammar (Nahw & Sarf)", 35),
            SyllabusWeight("Arabic Literature & Translation", 20),
            SyllabusWeight("Islamiat & Quranic Studies", 20),
            SyllabusWeight("Pedagogy", 15),
            SyllabusWeight("Urdu & English Basics", 10),
        ),
        keySubjects = listOf("Arabic Grammar", "Arabic Translation", "Islamiat", "Pedagogy", "Urdu"),
    ),
    TT(
        code = "TT",
        shortTitle = "TT",
        fullTitleEn = "Theology Teacher",
        titleUr = "تھیالوجی ٹیچر (دینیات)",
        bps = "BPS-15",
        focusGrades = "Class 6 – 12 Islamiat & Ethics",
        syllabusBreakdown = listOf(
            SyllabusWeight("Quran, Tafseer & Tajweed", 25),
            SyllabusWeight("Hadith, Seerah & Fiqh", 25),
            SyllabusWeight("Islamic History & KPTBB Islamiat", 25),
            SyllabusWeight("Pedagogy", 15),
            SyllabusWeight("Urdu & Arabic Basics", 10),
        ),
        keySubjects = listOf("Quran & Tafseer", "Hadith & Fiqh", "Seerah & Islamic History", "Pedagogy", "Urdu"),
    ),
    DM(
        code = "DM",
        shortTitle = "DM",
        fullTitleEn = "Drawing Master",
        titleUr = "ڈرائنگ ماسٹر",
        bps = "BPS-15",
        focusGrades = "Class 6 – 10 Art & Technical Drawing",
        syllabusBreakdown = listOf(
            SyllabusWeight("Fine Arts, Color Theory & Perspective", 30),
            SyllabusWeight("Technical & Geometrical Drawing", 25),
            SyllabusWeight("Pakistani Heritage Arts & Calligraphy", 15),
            SyllabusWeight("Pedagogy", 15),
            SyllabusWeight("English, Urdu & GK", 15),
        ),
        keySubjects = listOf("Color Theory & Sketching", "Geometrical Drawing", "Calligraphy & Art History", "Pedagogy"),
    ),
    SST(
        code = "SST",
        shortTitle = "SST",
        fullTitleEn = "Secondary School Teacher",
        titleUr = "سیکنڈری اسکول ٹیچر",
        bps = "BPS-16",
        focusGrades = "Class 9 – 12 (General / Bio-Chem / Math-Phys)",
        syllabusBreakdown = listOf(
            SyllabusWeight("Subject Specialization (Science/Math/Arts)", 45),
            SyllabusWeight("Pedagogy & Educational Psychology", 25),
            SyllabusWeight("English (Academic & Grammar)", 15),
            SyllabusWeight("Pak Studies, Islamiat & Current Affairs", 15),
        ),
        keySubjects = listOf("Physics", "Chemistry", "Biology", "Mathematics", "English", "Pedagogy"),
    ),
    OTHER(
        code = "OTHER",
        shortTitle = "PET / IT / Qari",
        fullTitleEn = "PET, Qari, IT & Other Teaching Posts",
        titleUr = "پی ای ٹی، قاری، آئی ٹی و دیگر آسامیاں",
        bps = "BPS-12 to 17",
        focusGrades = "All School Cadres (KP ETEA / KPPSC)",
        syllabusBreakdown = listOf(
            SyllabusWeight("Specialized Cadre Subject (PE / Tajweed / CS)", 50),
            SyllabusWeight("Pedagogy & Assessment", 20),
            SyllabusWeight("English, Urdu & General Knowledge", 30),
        ),
        keySubjects = listOf("Physical Education", "Computer Science", "Tajweed & Qiraat", "Pedagogy", "General Knowledge"),
    );

    companion object {
        fun fromCode(code: String): TeacherPostOption =
            entries.firstOrNull { it.code == code } ?: PST
    }
}

data class SchoolClassOption(
    val number: Int,
    val gradeKey: String,
    val titleEn: String,
    val titleUr: String,
    val stageEn: String,
    val stageUr: String,
)

object CurriculumCatalog {
    val schoolClasses = listOf(
        SchoolClassOption(1, "Class 1", "Class 1", "جماعت اول", "Primary", "پرائمری"),
        SchoolClassOption(2, "Class 2", "Class 2", "جماعت دوم", "Primary", "پرائمری"),
        SchoolClassOption(3, "Class 3", "Class 3", "جماعت سوم", "Primary", "پرائمری"),
        SchoolClassOption(4, "Class 4", "Class 4", "جماعت چہارم", "Primary", "پرائمری"),
        SchoolClassOption(5, "Class 5", "Class 5", "جماعت پنجم", "Primary", "پرائمری"),
        SchoolClassOption(6, "Class 6", "Class 6", "جماعت ششم", "Middle", "مڈل"),
        SchoolClassOption(7, "Class 7", "Class 7", "جماعت ہفتم", "Middle", "مڈل"),
        SchoolClassOption(8, "Class 8", "Class 8", "جماعت ہشتم", "Middle", "مڈل"),
        SchoolClassOption(9, "Class 9", "Class 9", "جماعت نہم", "Matric", "میٹرک"),
        SchoolClassOption(10, "Class 10", "Class 10", "جماعت دہم", "Matric", "میٹرک"),
    )

    val gradeLevels = listOf(
        "Class 1",
        "Class 2",
        "Class 3",
        "Class 4",
        "Class 5",
        "Class 6",
        "Class 7",
        "Class 8",
        "Class 9",
        "Class 10",
        "Class 11",
        "Class 12",
    )

    val subjects = listOf(
        "General Science",
        "Mathematics",
        "English",
        "Urdu",
        "Islamiat",
        "Pak Studies",
        "Social Studies",
        "Physics",
        "Chemistry",
        "Biology",
        "Computer Science",
        "Arabic",
        "Drawing / Fine Arts",
        "Pedagogy",
    )

    val languages = listOf("English", "Urdu", "Bilingual")

    val kpStarterTopics: Map<String, List<String>> = mapOf(
        "PST" to listOf(
            "KPTBB Class 5 General Science: Classification & Microorganisms",
            "KPTBB Class 5 Math: Fractions, Percentages & Unitary Method",
            "ETEA Pedagogy: Bloom's Taxonomy & Child-Centered Teaching",
            "English Grammar: Tenses, Parts of Speech & Active/Passive",
        ),
        "CT" to listOf(
            "KPTBB Class 8 Science: Human Nervous System & Cell Division",
            "KP Classroom Assessment: Formative vs Summative Evaluation",
            "KPTBB Class 8 Mathematics: Algebra, Simultaneous Equations & Sets",
            "Pakistan Movement & Constitutional History (1940–1973)",
        ),
        "AT" to listOf(
            "Ilm-un-Nahw: Marfoo'at, Mansoobat & Majroorat",
            "Ilm-us-Sarf: Six Abwab of Thulathi Mujarrad",
            "Quranic Arabic Vocabulary & Comprehension (Class 6–10)",
            "Teaching Arabic Language Skills in Secondary Schools",
        ),
        "TT" to listOf(
            "Usool-e-Tafseer & Makki/Madani Surahs Overview",
            "Sihah Sittah & Principles of Hadith Verification",
            "Fiqh of Ibadat & Social Ethics in Islam",
            "KPTBB Islamiat Compulsory (Class 9–10) Key Verses & Ahadith",
        ),
        "DM" to listOf(
            "Elements & Principles of Art, Color Wheel & Shading",
            "Geometrical Constructions, Orthographic & Isometric Projection",
            "Islamic Calligraphy Styles & Gandhara / KP Craft Heritage",
            "Practical Assessment & Studio Management for Art Teachers",
        ),
        "SST" to listOf(
            "KPTBB Class 9–10 Physics: Kinematics, Dynamics & Optics",
            "KPTBB Class 9–10 Biology & Chemistry: Cell Biology & Bonding",
            "Educational Psychology: Piaget, Vygotsky & Curriculum Design",
            "KPTBB Class 9–10 Mathematics: Matrices, Quadratics & Trigonometry",
        ),
        "OTHER" to listOf(
            "PET: Anatomy, Sports Rules & Physical Fitness Testing",
            "IT Teacher: Networking, Databases, Python & Digital Literacy",
            "Qari / Qaria: Makharij, Sifaat & Rules of Noon Sakinah",
            "General Knowledge: KP Geography, Rivers, Passes & Current Affairs",
        ),
    )
}
