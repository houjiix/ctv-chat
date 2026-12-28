package com.chesssolver.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R
import com.chesssolver.app.analysis.ExplanationKind
import com.chesssolver.app.analysis.MoveExplanation
import com.chesssolver.app.analysis.MoveQuality
import com.chesssolver.app.analysis.evalText
import com.chesssolver.app.analysis.whiteEvalFraction
import com.chesssolver.app.chess.GameState
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.chess.PositionStatus
import com.chesssolver.app.chess.Color as ChessColor
import com.chesssolver.app.ui.theme.BoardTheme
import com.chesssolver.app.ui.theme.LocalReducedMotion

fun pieceTypeNameRes(type: PieceType?): Int = when (type) {
    PieceType.PAWN -> R.string.piece_pawn
    PieceType.KNIGHT -> R.string.piece_knight
    PieceType.BISHOP -> R.string.piece_bishop
    PieceType.ROOK -> R.string.piece_rook
    PieceType.QUEEN -> R.string.piece_queen
    PieceType.KING -> R.string.piece_king
    null -> R.string.piece_piece
}

/** Turn one factual explanation into a sentence in the current language. */
@Composable
fun explanationText(fact: MoveExplanation): String {
    val piece = stringResource(pieceTypeNameRes(fact.piece))
    val captured = stringResource(pieceTypeNameRes(fact.captured))
    val promotion = stringResource(pieceTypeNameRes(fact.promotion))
    val square = fact.square ?: ""
    val from = fact.fromSquare ?: ""
    return when (fact.kind) {
        ExplanationKind.CHECK -> stringResource(R.string.fact_check)
        ExplanationKind.CHECKMATE -> stringResource(R.string.fact_checkmate)
        ExplanationKind.STALEMATE -> stringResource(R.string.fact_stalemate)
        ExplanationKind.CAPTURE -> stringResource(R.string.fact_capture, piece, captured, square)
        ExplanationKind.EN_PASSANT -> stringResource(R.string.fact_en_passant, piece, square)
        ExplanationKind.CASTLE_KINGSIDE -> stringResource(R.string.fact_castle_kingside)
        ExplanationKind.CASTLE_QUEENSIDE -> stringResource(R.string.fact_castle_queenside)
        ExplanationKind.PROMOTION -> stringResource(R.string.fact_promotion, promotion, square)
        ExplanationKind.FORK -> stringResource(R.string.fact_fork, piece, square, fact.count)
        ExplanationKind.CENTER_CONTROL -> stringResource(R.string.fact_center, piece, square)
        ExplanationKind.DEVELOPMENT -> stringResource(R.string.fact_development, piece, from, square)
        ExplanationKind.ENGINE_CHOICE -> stringResource(R.string.fact_engine_choice)
        ExplanationKind.EVAL_WHITE_EDGE -> stringResource(R.string.fact_eval_white)
        ExplanationKind.EVAL_BLACK_EDGE -> stringResource(R.string.fact_eval_black)
        ExplanationKind.EVAL_BALANCED -> stringResource(R.string.fact_eval_balanced)
        ExplanationKind.MATE_WHITE -> stringResource(R.string.fact_mate_white, fact.count)
        ExplanationKind.MATE_BLACK -> stringResource(R.string.fact_mate_black, fact.count)
        ExplanationKind.TERMINAL_CHECKMATE -> stringResource(R.string.fact_terminal_checkmate)
        ExplanationKind.TERMINAL_STALEMATE -> stringResource(R.string.fact_terminal_stalemate)
    }
}

@Composable
fun ExplanationList(facts: List<MoveExplanation>, modifier: Modifier = Modifier) {
    val motion = if (LocalReducedMotion.current) Modifier else Modifier.animateContentSize()
    Column(modifier = modifier.then(motion), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        facts.forEach { fact ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "•",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = explanationText(fact),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

/** Horizontal evaluation bar: the light section shows White's share. */
@Composable
fun EvalBar(
    centipawns: Int?,
    mateIn: Int?,
    modifier: Modifier = Modifier,
    lightColor: Color = Color(0xFFF2EFE6),
    darkColor: Color = Color(0xFF2B2B2B)
) {
    val target = whiteEvalFraction(centipawns, mateIn)
    val fraction by animateFloatAsState(
        targetValue = target,
        label = "evaluationBar"
    )
    val whiteWeight = fraction.coerceIn(0.02f, 0.98f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(darkColor)
    ) {
        Box(
            Modifier
                .weight(whiteWeight)
                .fillMaxHeight()
                .background(lightColor)
        )
        Spacer(Modifier.weight(1f - whiteWeight))
    }
}

@Composable
fun EvalPill(
    centipawns: Int?,
    mateIn: Int?,
    pov: ChessColor = ChessColor.WHITE,
    modifier: Modifier = Modifier
) {
    val text = evalText(centipawns, mateIn, pov)
    val side: ChessColor? = when {
        mateIn != null && mateIn != 0 -> if (mateIn * pov.sign > 0) pov else pov.opponent
        (centipawns ?: 0) * pov.sign > 30 -> pov
        (centipawns ?: 0) * pov.sign < -30 -> pov.opponent
        else -> null
    }
    val color = when (side) {
        ChessColor.WHITE -> Color(0xFFF2EFE6)
        ChessColor.BLACK -> Color(0xFF2B2B2B)
        null -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when (side) {
        ChessColor.WHITE -> Color(0xFF1F1D1A)
        ChessColor.BLACK -> Color(0xFFF2EFE6)
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = contentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

fun qualityLabelRes(quality: MoveQuality): Int = when (quality) {
    MoveQuality.BEST -> R.string.quality_best
    MoveQuality.GOOD -> R.string.quality_good
    MoveQuality.INACCURACY -> R.string.quality_inaccuracy
    MoveQuality.MISTAKE -> R.string.quality_mistake
    MoveQuality.BLUNDER -> R.string.quality_blunder
}

@Composable
fun qualityColor(quality: MoveQuality): Color = when (quality) {
    MoveQuality.BEST -> MaterialTheme.colorScheme.secondary
    MoveQuality.GOOD -> Color(0xFF7FA88A)
    MoveQuality.INACCURACY -> Color(0xFFD9A441)
    MoveQuality.MISTAKE -> Color(0xFFE07A2F)
    MoveQuality.BLUNDER -> MaterialTheme.colorScheme.error
}

@Composable
fun QualityBadge(quality: MoveQuality, modifier: Modifier = Modifier) {
    val color = qualityColor(quality)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = stringResource(qualityLabelRes(quality)),
            color = color,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }
}

/** Scrollable move list with clickable plies. */
@Composable
fun MoveHistory(
    game: GameState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (game.moves.isEmpty()) {
        Text(
            text = stringResource(R.string.no_moves_yet),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier
        )
        return
    }
    val pairCount = (game.moves.size + 1) / 2
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(count = pairCount) { pair ->
            val whiteIndex = pair * 2
            val blackIndex = whiteIndex + 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${pair + 1}.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.width(32.dp)
                )
                MoveChip(
                    san = game.sans[whiteIndex],
                    selected = game.cursor == whiteIndex + 1,
                    onClick = { onSelect(whiteIndex + 1) },
                    modifier = Modifier.weight(1f)
                )
                if (blackIndex < game.moves.size) {
                    MoveChip(
                        san = game.sans[blackIndex],
                        selected = game.cursor == blackIndex + 1,
                        onClick = { onSelect(blackIndex + 1) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MoveChip(
    san: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            text = san,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Small square preview of the selected board colour pair. */
@Composable
fun BoardThemeSwatch(theme: BoardTheme, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(theme.light)
    ) {
        Row {
            Box(Modifier.width(14.dp).height(24.dp).background(theme.light))
            Box(Modifier.width(14.dp).height(24.dp).background(theme.dark))
        }
    }
}

/** Row of selectable option chips. Each option is a key paired with a label. */
@Composable
fun ChoiceChips(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (key, label) ->
            val isSelected = key == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 0.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(key) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun PreferenceSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** One line that tells whose turn it is or that the game has ended. */
@Composable
fun TurnStatusLine(
    status: PositionStatus,
    sideToMove: ChessColor,
    modifier: Modifier = Modifier
) {
    val text = when (status) {
        PositionStatus.CHECKMATE -> stringResource(
            if (sideToMove == ChessColor.WHITE) R.string.status_checkmate_black_wins else R.string.status_checkmate_white_wins
        )
        PositionStatus.STALEMATE -> stringResource(R.string.status_stalemate)
        PositionStatus.CHECK -> stringResource(
            if (sideToMove == ChessColor.WHITE) R.string.status_white_in_check else R.string.status_black_in_check
        )
        PositionStatus.ONGOING -> stringResource(
            if (sideToMove == ChessColor.WHITE) R.string.status_white_to_move else R.string.status_black_to_move
        )
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = when (status) {
            PositionStatus.CHECKMATE, PositionStatus.CHECK -> MaterialTheme.colorScheme.error
            PositionStatus.STALEMATE -> MaterialTheme.colorScheme.primary
            PositionStatus.ONGOING -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
    )
}

/** Text badge for a win/draw marker used in the review summary. */
@Composable
fun QualityCount(quality: MoveQuality, count: Int, modifier: Modifier = Modifier) {
    val color = qualityColor(quality)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
        Text(
            text = stringResource(qualityLabelRes(quality)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
    }
}

