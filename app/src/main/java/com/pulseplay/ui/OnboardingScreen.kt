package com.pulseplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseplay.ui.theme.PulseTheme
import com.pulseplay.ui.theme.PulseTheme.DawiMidnight

data class OnboardingState(val name: String, val theme: PulseTheme)

data class OnboardingCallbacks(
    val onNameChange: (String) -> Unit,
    val onThemeChange: (PulseTheme) -> Unit,
    val onComplete: (Boolean) -> Unit,
)

@Composable
fun OnboardingScreen(state: OnboardingState, callbacks: OnboardingCallbacks) {
    val palette = com.pulseplay.ui.theme.pulsePalette(state.theme)
    Column(
        Modifier.fillMaxSize().background(palette.background).padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(tx("Welcome to DAWI"), color = palette.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(tx("Make your listening space yours."), color = palette.textMuted)
        Spacer(Modifier.height(28.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(palette.surface).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(tx("What should we call you?"), color = palette.textPrimary, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = state.name,
                onValueChange = callbacks.onNameChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(tx("Your first name (optional)")) },
            )
            Text(tx("Pick a favorite theme"), color = palette.textPrimary, fontWeight = FontWeight.Bold)
            (listOf(DawiMidnight) + PulseTheme.selectable.filterNot { it == DawiMidnight }.take(5)).chunked(3).forEach { themes ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    themes.forEach { option ->
                        val selected = option == state.theme
                        Box(
                            Modifier.weight(1f).clip(CircleShape)
                                .background(if (selected) option.primary else option.background)
                                .clickable { callbacks.onThemeChange(option) }
                                .padding(horizontal = 8.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                tx(option.title),
                                color = if (option.isLight) Color(0xFF141414) else Color.White,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(3 - themes.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Button(
                onClick = { callbacks.onComplete(false) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent()),
            ) {
                Text(tx("Continue"))
            }
            androidx.compose.material3.TextButton(
                onClick = { callbacks.onComplete(true) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(tx("Skip")) }
        }
    }
}
