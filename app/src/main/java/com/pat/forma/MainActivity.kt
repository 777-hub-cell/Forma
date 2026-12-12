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
                        onOpenPhysics = { nav.navigate("physics") { launchSingleTop = true } }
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
                            onTopic = { if (it.id == "foundations") openLesson() }
                        )
                    }
                }
            }
        }
    }
}
