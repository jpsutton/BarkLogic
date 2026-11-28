package io.github.jpsutton.barklogic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.jpsutton.barklogic.R

@Composable
fun MenuScreen(vm: GameViewModel, onRules: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        val saved = vm.saved
        Button(onClick = vm::play, Modifier.fillMaxWidth()) {
            Text(
                if (saved != null) stringResource(R.string.resume_level, saved.number)
                else stringResource(R.string.play_level, vm.levelNumber),
            )
        }
        if (saved != null) {
            OutlinedButton(onClick = vm::restartLevel, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.restart_level, saved.number))
            }
        }
        OutlinedButton(onClick = onRules, Modifier.fillMaxWidth()) { Text(stringResource(R.string.how_to_play)) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.auto_mark), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.auto_mark_summary), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = vm.autoMark, onCheckedChange = vm::chooseAutoMark)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.pattern_mode), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.pattern_mode_summary), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = vm.patternMode, onCheckedChange = vm::choosePatternMode)
        }
    }
}
