package com.dawi.player.ui

import androidx.compose.ui.res.stringResource
import com.dawi.player.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.dawi.player.ui.theme.PulseTheme
import com.dawi.player.ui.theme.PulseTheme.DawiMidnight

data class OnboardingState(val name: String, val theme: PulseTheme, val gender: String?)

data class OnboardingCallbacks(
    val onNameChange: (String) -> Unit,
    val onThemeChange: (PulseTheme) -> Unit,
    val onGenderChange: (String?) -> Unit,
    val onComplete: (Boolean) -> Unit,
    val onRestoreBackup: () -> Unit,
)

@Composable
fun OnboardingScreen(state: OnboardingState, callbacks: OnboardingCallbacks) {
    val palette = com.dawi.player.ui.theme.pulsePalette(state.theme)
    Column(
        Modifier.fillMaxSize().background(palette.background).padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.welcome_to_dawi), color = palette.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.make_your_listening_space_yours), color = palette.textMuted)
        Spacer(Modifier.height(28.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(palette.surface).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.what_should_we_call_you), color = palette.textPrimary, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = state.name,
                onValueChange = callbacks.onNameChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.your_first_name_optional)) },
            )
            Text(stringResource(R.string.gender_optional), color = palette.textPrimary, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Male", "Female").forEach { option ->
                    val selected = state.gender == option
                    Box(
                        Modifier.weight(1f).clip(CircleShape)
                            .background(if (selected) palette.accent else palette.elevated)
                            .clickable { callbacks.onGenderChange(option) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(if (option == "Female") R.string.gender_female else R.string.gender_male), color = if (selected) palette.onAccent() else palette.textPrimary)
                    }
                }
            }
            Text(stringResource(R.string.pick_a_favorite_theme), color = palette.textPrimary, fontWeight = FontWeight.Bold)
            PulseTheme.selectable.chunked(3).forEach { themes ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    themes.forEach { option ->
                        val selected = option == state.theme
                        Box(
                            Modifier.weight(1f).clip(CircleShape)
                                .background(if (option.isLight) option.background else option.background)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.textMuted.copy(alpha = 0.35f),
                                    shape = CircleShape,
                                )
                                .clickable { callbacks.onThemeChange(option) }
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(option.primary))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(option.titleRes),
                                    color = if (option.isLight) Color(0xFF141414) else Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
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
                Text(stringResource(R.string.continue_action))
            }
            androidx.compose.material3.TextButton(
                onClick = callbacks.onRestoreBackup,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(stringResource(R.string.restore_from_backup)) }
            androidx.compose.material3.TextButton(
                onClick = { callbacks.onComplete(true) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(stringResource(R.string.skip)) }
        }
    }
}
