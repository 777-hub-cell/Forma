package com.pat.forma

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun InfoScreen(page: String, onBack: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    LanguagePage {
        BackRow("Settings", onBack)
        if (page == "ai") {
            var hasKey by remember { mutableStateOf(KeyVault.exists(context)) }
            Label("AI & API usage", 28)
            SoftCard {
                Label("${Usage.today(context)} of $DAILY_LIMIT questions used today", 18)
                Label("Resets at midnight UTC. Model: $MODEL (DeepSeek).", 13, Muted)
            }
            SoftCard {
                Label(if (hasKey) "API key saved on this phone" else "Paste your DeepSeek API key to use the AI features.", 14)
                if (!hasKey) KeyEntry { key ->
                    KeyVault.save(context, key)
                    hasKey = true
                }
                if (hasKey) Label("Remove key", 15, CoralText, modifier = Modifier.clickable {
                    KeyVault.clear(context)
                    hasKey = false
                }.padding(vertical = 12.dp))
            }
        } else {
            val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
            Label("About FORMA", 28)
            SoftCard {
                Label("Version $version", 16)
                Label("A personal, offline-first app for maths, physics, drawing and notes. The AI instructor uses DeepSeek and needs a connection.", 14, Muted)
            }
        }
    }
}
