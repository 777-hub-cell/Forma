package com.pat.forma

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
            val used = Usage.today(context)
            SoftCard {
                Label("$used of $DAILY_LIMIT questions used today", 18)
                ProgressBar(used / DAILY_LIMIT.toFloat())
                Label("Resets at midnight UTC. Model: $MODEL.", 13, Muted)
            }
            Label("DeepSeek API key", 16, weight = FontWeight.Medium)
            if (hasKey) {
                Label("Your key is saved on this phone.", 14, Muted)
                OutlineButton("Remove key") {
                    KeyVault.clear(context)
                    hasKey = false
                }
            } else KeyEntry { key ->
                KeyVault.save(context, key)
                hasKey = true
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
