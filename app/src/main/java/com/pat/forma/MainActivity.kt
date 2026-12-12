package com.pat.forma

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            val nav = rememberNavController()
            NavHost(nav, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        onOpenMath = { nav.navigate("math") { launchSingleTop = true } },
                        onOpenPhysics = { nav.navigate("physics") { launchSingleTop = true } },
                        onOpenSettings = { nav.navigate("settings") { launchSingleTop = true } }
                    )
                }
                composable("settings") {
                    SettingsScreen({ nav.popBackStack() }, { nav.navigate("profile") }, { nav.navigate("records") })
                }
                composable("profile") { ProfileScreen({ nav.popBackStack() }, { nav.navigate("editProfile") }) }
                composable("editProfile") { EditProfileScreen { nav.popBackStack() } }
                composable("records") { RecordsScreen({ nav.popBackStack() }) { nav.navigate("record/$it") } }
                composable("record/{kind}") { entry ->
                    RecordScreen(entry.arguments?.getString("kind").orEmpty()) { nav.popBackStack() }
                }
                composable("stage") {
                    StageScreen(
                        "classical-mechanics",
                        onBack = { nav.popBackStack() },
                        onChapter = { nav.navigate("chapter/$it") { launchSingleTop = true } }
                    )
                }
                composable("chapter/{id}") { entry ->
                    ChapterScreen(
                        "classical-mechanics",
                        entry.arguments?.getString("id").orEmpty(),
                        onBack = { nav.popBackStack() },
                        // Only one lesson file exists so far.
                        onLesson = { nav.navigate("lesson") { launchSingleTop = true } }
                    )
                }
                composable("lesson") { LessonScreen(onBack = { nav.popBackStack() }) }
                for ((route, subject) in listOf("math" to mathematics, "physics" to physics)) {
                    composable(route) {
                        val openLesson = { nav.navigate("lesson") { launchSingleTop = true } }
                        SubjectScreen(
                            subject,
                            onBack = { nav.popBackStack("home", inclusive = false) },
                            onBegin = { if (subject == physics) openLesson() },
                            onTopic = {
                                if (it.id == "foundations") openLesson()
                                if (it.id == "mechanics") nav.navigate("stage") { launchSingleTop = true }
                            }
                        )
                    }
                }
            }
        }
    }
}
