package io.github.jpsutton.barklogic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jpsutton.barklogic.R
import io.github.jpsutton.barklogic.game.Game
import io.github.jpsutton.barklogic.game.Status
import io.github.jpsutton.barklogic.solver.Geometry
import io.github.jpsutton.barklogic.solver.Hint
import io.github.jpsutton.barklogic.solver.HintText

/** Levels that show the one-line rules tip (spec/v0-decisions.md, 7). */
private const val TIP_LEVELS = 4

/** Screens shorter than this skip the rules card so the board stays on one screen. */
private val RULES_CARD_MIN_HEIGHT = 720.dp

@Composable
fun GameScreen(vm: GameViewModel, onMenu: () -> Unit) {
    val state = vm.game ?: return
    val level = state.level
    val hint = vm.hint

    val highlight = remember(hint, level) { hintCells(hint, level.size, level.regionMap) }
    val target = when (hint) {
        is Hint.Dog -> hint.cell
        is Hint.NoDog -> hint.cell
        else -> null
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
    // The rules card needs room; on short screens the board and buttons come first.
    val showRulesCard = maxHeight >= RULES_CARD_MIN_HEIGHT
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onMenu) { Text(stringResource(R.string.menu)) }
            Text(
                stringResource(R.string.level_number, vm.playing),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            val heartsLabel = stringResource(R.string.hearts_description, state.hearts, Game.START_HEARTS)
            Text(
                "♥".repeat(state.hearts) + "♡".repeat(Game.START_HEARTS - state.hearts),
                Modifier.semantics { contentDescription = heartsLabel },
                color = Color(0xFFD94452),
                fontSize = 22.sp,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.moves, state.moves))
            Text(stringResource(R.string.dogs_placed, state.dogsPlaced, level.size))
        }
        if (showRulesCard) RulesCard()
        if (vm.playing <= TIP_LEVELS) {
            Text(stringResource(R.string.rules_tip), style = MaterialTheme.typography.bodyMedium)
        }
        BoardView(
            state = state,
            highlight = highlight,
            target = target,
            patternMode = vm.patternMode,
            onTap = vm::tap,
            onDoubleTap = vm::doubleTap,
            onDrag = vm::drag,
        )
        if (hint != null) {
            Text(
                hintMessage(hint),
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .padding(12.dp),
            )
        } else {
            Spacer(Modifier.height(0.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = vm::undo, enabled = state.canUndo, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.undo))
            }
            OutlinedButton(
                onClick = vm::showHint,
                enabled = state.status == Status.PLAYING,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.hint)) }
        }
    }
    if (state.status == Status.PLAYING && state.hearts == 1 && !vm.lowLifeDismissed) {
        // Dims the screen and takes the tap that dismisses it, so the tap does not reach the board.
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    vm.dismissLowLifeWarning()
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.last_heart),
                Modifier.padding(32.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    }

    when (state.status) {
        Status.WON -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.level_complete)) },
            text = { Text(stringResource(R.string.win_summary, state.moves, state.hearts, Game.START_HEARTS)) },
            confirmButton = { Button(onClick = vm::next) { Text(stringResource(R.string.next_level)) } },
            dismissButton = { TextButton(onClick = onMenu) { Text(stringResource(R.string.menu)) } },
        )
        Status.FAILED -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.out_of_hearts)) },
            text = { Text(stringResource(R.string.fail_text)) },
            confirmButton = { Button(onClick = vm::retry) { Text(stringResource(R.string.retry)) } },
            dismissButton = { TextButton(onClick = onMenu) { Text(stringResource(R.string.back)) } },
        )
        Status.PLAYING -> Unit
    }
}

@Composable
private fun hintMessage(hint: Hint): String = when (hint) {
    is Hint.Dog -> stringResource(R.string.hint_dog) + " " + HintText.reason(hint)
    is Hint.NoDog -> stringResource(R.string.hint_no_dog) + " " + HintText.reason(hint)
    is Hint.MarksContradict -> HintText.reason(hint)
    Hint.None -> stringResource(R.string.hint_none)
}

/** Cells of the groups a hint is about, lightened on the board. */
private fun hintCells(hint: Hint?, n: Int, regionMap: IntArray): Set<Int> {
    val deduction = when (hint) {
        is Hint.Dog -> hint.deduction
        is Hint.NoDog -> hint.deduction
        is Hint.MarksContradict -> return hint.cells.toSet()
        else -> return emptySet()
    }
    val geo = Geometry(n, regionMap)
    return deduction.groups.flatMap { geo.cells(it).toList() }.toSet()
}
