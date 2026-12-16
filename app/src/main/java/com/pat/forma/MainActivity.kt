package com.pat.forma

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Appearance.load(this)
        Reminders.reschedule(this)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            androidx.compose.runtime.LaunchedEffect(Appearance.dark) {
                val t = android.graphics.Color.TRANSPARENT
                val style = if (Appearance.dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val nav = rememberNavController()
            NavHost(nav, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        onOpenMath = { nav.navigate("math") { launchSingleTop = true } },
                        onOpenPhysics = { nav.navigate("physics") { launchSingleTop = true } },
                        onOpenSettings = { nav.navigate("settings") { launchSingleTop = true } },
                        onOpenLanguages = { nav.navigate("languages") { launchSingleTop = true } },
                        onOpenPractice = { nav.navigate("practice") { launchSingleTop = true } },
                        onOpenBiology = { nav.navigate("biology") { launchSingleTop = true } },
                        onOpenDrawing = { nav.navigate("drawing") { launchSingleTop = true } },
                        onOpenLesson = { nav.navigate("lesson/$it") { launchSingleTop = true } }
                    )
                }
                composable("drawing") {
                    DrawingScreen(
                        onBack = { nav.popBackStack() },
                        onFoundations = { nav.navigate("drawing/foundations") { launchSingleTop = true } },
                        onReview = { nav.navigate("drawing/review") { launchSingleTop = true } }
                    )
                }
                composable("drawing/review") {
                    DrawingReviewScreen(
                        onBack = { nav.popBackStack() },
                        onUploaded = { file, focus ->
                            nav.navigate("drawing/reviewed/$file?focus=$focus") { launchSingleTop = true }
                        }
                    )
                }
                composable(
                    "drawing/reviewed/{file}?focus={focus}",
                    arguments = listOf(navArgument("focus") { type = NavType.StringType; defaultValue = "" })
                ) { entry ->
                    DrawingUploadedScreen(
                        entry.arguments?.getString("file").orEmpty(),
                        entry.arguments?.getString("focus").orEmpty(),
                        onBack = { nav.popBackStack() }
                    )
                }
                composable("drawing/foundations") {
                    DrawingFoundationsScreen(
                        onBack = { nav.popBackStack() },
                        onChapter = { nav.navigate("drawing/chapter/$it") { launchSingleTop = true } }
                    )
                }
                composable("drawing/chapter/{id}") { entry ->
                    DrawingChapterScreen(entry.arguments?.getString("id").orEmpty()) { nav.popBackStack() }
                }
                composable("settings") {
                    SettingsScreen(
                        onBack = { nav.popBackStack() },
                        onProfile = { nav.navigate("profile") },
                        onRecords = { nav.navigate("records") },
                        onAppearance = { nav.navigate("appearance") },
                        onLearning = { nav.navigate("learningPrefs") },
                        onPractice = { nav.navigate("practicePrefs") },
                        onReminders = { nav.navigate("reminders") }
                    )
                }
                composable("learningPrefs") { LearningPreferencesScreen { nav.popBackStack() } }
                composable("practicePrefs") { PracticePreferencesScreen { nav.popBackStack() } }
                composable("reminders") {
                    RemindersScreen { nav.popBackStack() }
                }
                composable("appearance") {
                    AppearanceScreen { nav.popBackStack() }
                }
                composable("profile") { ProfileScreen({ nav.popBackStack() }, { nav.navigate("editProfile") }) }
                composable("editProfile") { EditProfileScreen { nav.popBackStack() } }
                composable("records") { RecordsScreen({ nav.popBackStack() }) { nav.navigate("record/$it") } }
                composable("record/{kind}") { entry ->
                    RecordScreen(entry.arguments?.getString("kind").orEmpty()) { nav.popBackStack() }
                }
                composable("stage/{stage}") { entry ->
                    val stage = entry.arguments?.getString("stage").orEmpty()
                    StageScreen(
                        stage,
                        onBack = { nav.popBackStack() },
                        onChapter = { nav.navigate("chapter/$stage/$it") { launchSingleTop = true } }
                    )
                }
                composable("chapter/{stage}/{id}") { entry ->
                    ChapterScreen(
                        entry.arguments?.getString("stage").orEmpty(),
                        entry.arguments?.getString("id").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onLesson = { lessonId -> nav.navigate("lesson/$lessonId") { launchSingleTop = true } }
                    )
                }
                composable("lesson/{id}") { entry ->
                    LessonScreen(
                        entry.arguments?.getString("id").orEmpty(),
                        onBack = { nav.popBackStack() }
                    )
                }
                composable("practice") {
                    PracticeScreen(
                        onBack = { nav.popBackStack() },
                        onStart = { nav.navigate("practice/session/$it") { launchSingleTop = true } }
                    )
                }
                composable("practice/session/{id}") { entry ->
                    PracticeSessionScreen(entry.arguments?.getString("id").orEmpty(), onExit = { nav.popBackStack() })
                }
                composable("languages") {
                    LanguagesScreen(
                        onBack = { nav.popBackStack() },
                        onJapanese = { nav.navigate("japanese") { launchSingleTop = true } }
                    )
                }
                composable("japanese") {
                    JapaneseCourseScreen(
                        onBack = { nav.popBackStack() },
                        onLesson = { nav.navigate("jalesson/$it") { launchSingleTop = true } },
                        onTalk = { nav.navigate("talk") { launchSingleTop = true } }
                    )
                }
                composable("jalesson/{id}") { entry ->
                    JapaneseLessonScreen(
                        entry.arguments?.getString("id").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onKana = { nav.navigate("kana/$it") { launchSingleTop = true } }
                    )
                }
                composable("kana/{index}") { entry ->
                    KanaScreen(
                        entry.arguments?.getString("index")?.toIntOrNull() ?: 0,
                        onBack = { nav.popBackStack() },
                        // Previous/Next replace this page, so Back always returns to the lesson.
                        onNavigate = { nav.navigate("kana/$it") { popUpTo("kana/{index}") { inclusive = true } } }
                    )
                }
                composable("talk") {
                    TalkScreen(
                        onBack = { nav.popBackStack() },
                        onOpen = { nav.navigate("conversation/$it") { launchSingleTop = true } }
                    )
                }
                composable("conversation/{id}") { entry ->
                    ConversationScreen(entry.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                }
                for ((route, subject) in listOf("math" to mathematics, "physics" to physics, "biology" to biology)) {
                    composable(route) {
                        SubjectScreen(
                            subject,
                            onBack = { nav.popBackStack("home", inclusive = false) },
                            onBegin = {
                                if (subject == physics) nav.navigate("stage/mechanics") else Unit
                            },
                            onTopic = {
                                if (subject == physics) nav.navigate("stage/${it.id}") { launchSingleTop = true }
                            }
                        )
                    }
                }
            }
        }
    }
}
