package com.belal.wikipediar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var selectedTopic by remember { mutableStateOf(WikiRepository.getTopic(this)) }
                var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(this)) }

                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Wikipediar", style = MaterialTheme.typography.headlineMedium)
                    Text("Baby Globe pops up every 15 minutes with a Wikipedia fact.")

                    if (!hasOverlay) {
                        Button(onClick = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                            )
                        }) {
                            Text("Grant 'Display Over Other Apps'")
                        }
                    }

                    Text("Topic Filter", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WikiRepository.TOPICS.keys.take(4).forEach { topic ->
                            FilterChip(
                                selected = selectedTopic == topic,
                                onClick = {
                                    selectedTopic = topic
                                    WikiRepository.setTopic(this@MainActivity, topic)
                                },
                                label = { Text(topic) }
                            )
                        }
                    }

                    Button(onClick = {
                        hasOverlay = Settings.canDrawOverlays(this@MainActivity)
                        if (hasOverlay) {
                            val req = PeriodicWorkRequestBuilder<FactWorker>(15, TimeUnit.MINUTES).build()
                            WorkManager.getInstance(this@MainActivity).enqueueUniquePeriodicWork(
                                "wikipediar_15m",
                                ExistingPeriodicWorkPolicy.UPDATE,
                                req
                            )
                            ContextCompat.startForegroundService(
                                this@MainActivity,
                                Intent(this@MainActivity, OverlayService::class.java)
                            )
                        }
                    }) {
                        Text("Start 15-Min Schedule & Test Now")
                    }
                }
            }
        }
    }
}