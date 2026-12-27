package com.cersat.magicsmoke.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cersat.magicsmoke.R
import com.cersat.magicsmoke.game.Engine
import com.cersat.magicsmoke.game.Rules
import com.cersat.magicsmoke.game.Upgrade
import kotlin.math.roundToInt

private val Bought = Color(0xFF2B2410)

// Три ветки растут вниз от общего корня; ступень открывается после предыдущей
@Composable
fun PrestigeTree(engine: Engine, about: String, onBuy: (Upgrade) -> Unit) {
	@Suppress("UNUSED_VARIABLE")
	val tick = engine.version
	var sel by remember { mutableStateOf<Upgrade?>(null) }
	val branches = Upgrade.entries
	Column(horizontalAlignment = Alignment.CenterHorizontally) {
		// Описание и ветки прокручиваются, покупка под ними видна всегда
		Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
			Text(about, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
			val rootShape = RoundedCornerShape(8.dp)
			Text(
				stringResource(R.string.tree_points, engine.freePoints()), color = Pal.Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp,
				modifier = Modifier.clip(rootShape).background(Bought).border(1.dp, Pal.Gold, rootShape).padding(horizontal = 12.dp, vertical = 6.dp)
			)
			Canvas(Modifier.fillMaxWidth().height(20.dp)) {
				val w = size.width / branches.size
				val mid = size.height / 2
				val line = 2.dp.toPx()
				drawLine(Pal.Gold, Offset(size.width / 2, 0f), Offset(size.width / 2, mid), line)
				drawLine(Pal.Gold, Offset(w / 2, mid), Offset(size.width - w / 2, mid), line)
				for (i in branches.indices) drawLine(Pal.Gold, Offset(w * (i + 0.5f), mid), Offset(w * (i + 0.5f), size.height), line)
			}
			Row(Modifier.fillMaxWidth()) {
				for (u in branches) {
					Column(Modifier.weight(1f).padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
						Text(branchName(u), color = Pal.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
						val level = engine.upgradeLevel(u)
						for ((i, price) in u.prices.withIndex()) {
							Canvas(Modifier.fillMaxWidth().height(8.dp)) {
								drawLine(if (i <= level) Pal.Gold else Pal.Line, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 2.dp.toPx())
							}
							Node(u, price, bought = i < level, next = i == level, selected = i == level && sel == u) {
								sel = if (sel == u) null else u
							}
						}
					}
				}
			}
		}
		val u = sel
		val price = u?.prices?.getOrNull(engine.upgradeLevel(u))
		if (u != null && price != null) {
			Text(
				branchEffect(u, engine.upgradeLevel(u)), color = Pal.Text, fontSize = 13.sp, textAlign = TextAlign.Center,
				modifier = Modifier.padding(top = 10.dp)
			)
			Button(enabled = engine.canUpgrade(u), onClick = { onBuy(u) }) {
				Text(stringResource(R.string.tree_buy, price), fontSize = 13.sp)
			}
		} else {
			Text(
				stringResource(R.string.tree_hint), color = Pal.Dim, fontSize = 12.sp, textAlign = TextAlign.Center,
				modifier = Modifier.padding(top = 10.dp)
			)
		}
	}
}

@Composable
private fun Node(u: Upgrade, price: Int, bought: Boolean, next: Boolean, selected: Boolean, onClick: () -> Unit) {
	val shape = RoundedCornerShape(8.dp)
	val color = if (bought || next) Pal.Gold else Pal.Dim
	Box(
		Modifier
			.fillMaxWidth()
			.height(44.dp)
			.clip(shape)
			.background(if (bought) Bought else Pal.Bg)
			.border(if (selected) 3.dp else 1.dp, if (bought || next) Pal.Gold else Pal.Line, shape)
			.clickable(enabled = next, onClick = onClick),
		contentAlignment = Alignment.Center
	) {
		Column(horizontalAlignment = Alignment.CenterHorizontally) {
			Text(branchStep(u), color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
			Text(if (bought) "✓" else "$price", color = color, fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
		}
	}
}

@Composable
private fun branchName(u: Upgrade): String = stringResource(
	when (u) {
		Upgrade.POCKET -> R.string.tree_pocket
		Upgrade.REROLL -> R.string.tree_reroll
		Upgrade.OFFLINE -> R.string.tree_offline
	}
)

// Подпись ступени: сколько она прибавляет
@Composable
private fun branchStep(u: Upgrade): String = when (u) {
	Upgrade.POCKET -> "+${Rules.POCKET_UP}"
	Upgrade.REROLL -> "−${rerollOff(1)}%"
	Upgrade.OFFLINE -> stringResource(R.string.tree_hours, Rules.OFFLINE_UP / 3600)
}

// Что изменит следующая ступень: сейчас → станет
@Composable
private fun branchEffect(u: Upgrade, level: Int): String = when (u) {
	Upgrade.POCKET -> stringResource(
		R.string.tree_pocket_d, Rules.POCKET + Rules.POCKET_UP * level, Rules.POCKET + Rules.POCKET_UP * (level + 1)
	)
	Upgrade.REROLL -> stringResource(R.string.tree_reroll_d, rerollOff(level), rerollOff(level + 1))
	Upgrade.OFFLINE -> stringResource(
		R.string.tree_offline_d, (Rules.OFFLINE_MAX + Rules.OFFLINE_UP * level) / 3600, (Rules.OFFLINE_MAX + Rules.OFFLINE_UP * (level + 1)) / 3600
	)
}

private fun rerollOff(level: Int): Int = (Rules.REROLL_UP * level * 100).roundToInt()
