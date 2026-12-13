package com.devinefon.roulettepro

import android.content.ContentValues
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

private val Gold = Color(0xFFD4AF37)
private val Bg = Color(0xFF080A0C)
private val Panel = Color(0xFF171A1E)
private val Red = Color(0xFFC8202B)
private val Green = Color(0xFF078A4B)
private val White = Color(0xFFF4F4F4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ProApp(HistoryStore(this)) }
    }
}

@Composable
private fun ProApp(store: HistoryStore) {
    val context = LocalContext.current
    var provider by remember { mutableStateOf("MANUAL ENTRY") }
    var input by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(store.load()) }
    var activeTab by remember { mutableStateOf("DASHBOARD") }
    var keypadExpanded by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    var showMessage by remember { mutableStateOf(false) }
    var importPreview by remember { mutableStateOf<List<Int>?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val parsed = parseRouletteCsv(raw)
                if (parsed.isEmpty()) { message = "No valid roulette numbers (0–36) found in this CSV."; showMessage = true }
                else importPreview = parsed
            } catch (e: Exception) { message = "Import failed: ${e.message ?: "unable to read file"}"; showMessage = true }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) try {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { out ->
                out.write("spin_index,number,color\n")
                history.forEachIndexed { i, n -> out.write("${i + 1},$n,${RouletteMath.color(n)}\n") }
            }
            message = "CSV export saved."; showMessage = true
        } catch (e: Exception) { message = "Export failed: ${e.message ?: "unable to write file"}"; showMessage = true }
    }
    fun save(newHistory: List<Int>) { history = newHistory; store.save(newHistory) }
    fun add(n: Int) {
        if (RouletteMath.isValid(n)) { save(history + n); input = ""; keyboard?.hide() }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Bg, surface = Panel, onSurface = White)) {
        Column(Modifier.fillMaxSize().background(Bg).padding(horizontal = 10.dp)) {
            Column(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.devine_logo), "DEVINE FON ROULETTE PRO logo", Modifier.size(54.dp), contentScale = ContentScale.Fit)
                Text("DEVINE FON ROULETTE PRO", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("EUROPEAN SINGLE ZERO • 0–36", color = Color.LightGray, fontSize = 9.sp)
            }
            ProviderPicker(provider) { provider = it }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    "DASHBOARD" -> Dashboard(history)
                    "ANALYSIS" -> AnalysisScreen(history)
                    "BACKTEST" -> BacktestScreen(history)
                    "DATA" -> DataScreen(history, onImport = { importLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) }, onExport = { exportLauncher.launch("devine_roulette_history.csv") }, onClear = { save(emptyList()) })
                }
            }
            CardPanel(Modifier.padding(top = 3.dp, bottom = 3.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("NUMBER KEYPAD", color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    TextButton(onClick = { keypadExpanded = !keypadExpanded }) {
                        Text(if (keypadExpanded) "HIDE ▲" else "SHOW ▼", color = Gold, fontWeight = FontWeight.Bold)
                    }
                }
                if (keypadExpanded) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = input, onValueChange = { s -> if (s.length <= 2 && s.all(Char::isDigit)) input = s }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("Number 0–36") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        Button(onClick = { val n = input.toIntOrNull(); if (n != null && RouletteMath.isValid(n)) add(n) }, enabled = input.toIntOrNull()?.let { RouletteMath.isValid(it) } == true) { Text("ADD") }
                    }
                    // Show the ten most recently entered spins, newest first.
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("LAST 10 INPUT NUMBERS  •  NEWEST FIRST", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        val recentNumbers = history.takeLast(10).reversed()
                        if (recentNumbers.isEmpty()) {
                            Text("No numbers entered yet", color = Color.LightGray, fontSize = 10.sp)
                        } else {
                            recentNumbers.chunked(5).forEach { recentRow ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    recentRow.forEach { recent ->
                                        val recentRed = setOf(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36)
                                        val recentColor = when {
                                            recent == 0 -> Green
                                            recent in recentRed -> Red
                                            else -> Color(0xFF202326)
                                        }
                                        Box(Modifier.weight(1f).height(28.dp).background(recentColor, RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) {
                                            Text(recent.toString(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    repeat(5 - recentRow.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    // Larger 6-column touch keypad: minimum 52dp target height for easier tapping.
                    RoulettePocketButton(number = 0, modifier = Modifier.fillMaxWidth().height(54.dp)) { add(0) }
                    (1..36).toList().chunked(6).forEach { boardRow ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            boardRow.forEach { number ->
                                RoulettePocketButton(number = number, modifier = Modifier.weight(1f).height(54.dp)) { add(number) }
                            }
                        }
                    }
                    Text("Large touch buttons • Tap a coloured pocket to record the spin.", color = Color.LightGray, fontSize = 9.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (history.isNotEmpty()) save(history.dropLast(1)) }, modifier = Modifier.weight(1f), enabled = history.isNotEmpty()) { Text("UNDO") }
                        OutlinedButton(onClick = { input = "" }, modifier = Modifier.weight(1f)) { Text("CLEAR INPUT") }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("DASHBOARD", "ANALYSIS", "BACKTEST", "DATA").forEach { tab ->
                    Text(tab, color = if (activeTab == tab) Gold else Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { activeTab = tab }.padding(horizontal = 5.dp, vertical = 9.dp))
                }
            }
        }
        if (showMessage) AlertDialog(onDismissRequest = { showMessage = false }, confirmButton = { TextButton(onClick = { showMessage = false }) { Text("OK") } }, title = { Text("DEVINE ROULETTE") }, text = { Text(message) })
        importPreview?.let { imported -> AlertDialog(onDismissRequest = { importPreview = null }, title = { Text("Confirm CSV import") }, text = { Text("Found ${imported.size} valid numbers (0–36). Replace current history with this imported sequence?") }, confirmButton = { TextButton(onClick = { save(imported); provider = "CSV IMPORT"; importPreview = null; message = "Imported ${imported.size} results."; showMessage = true }) { Text("REPLACE HISTORY") } }, dismissButton = { TextButton(onClick = { importPreview = null }) { Text("CANCEL") } }) }
    }
}

@Composable
private fun RoulettePocketButton(number: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val redNumbers = setOf(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36)
    val pocketColor = when {
        number == 0 -> Green
        number in redNumbers -> Red
        else -> Color(0xFF202326)
    }
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = pocketColor,
            contentColor = Color.White
        )
    ) {
        Text(number.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable private fun Dashboard(history: List<Int>) {
    val reds = history.count { RouletteMath.color(it) == "RED" }
    val blacks = history.count { RouletteMath.color(it) == "BLACK" }
    val zeros = history.count { it == 0 }
    val outside = remember(history) { BetAnalysis.rankedOutside(history) }
    val insideNumbers = remember(history) { BetAnalysis.candidateNumbers(history, 5) }
    val neighbours = remember(history) { BetAnalysis.neighbors(history) }
    val signalColor = if (history.size < 20) Red else Color(0xFFFF9800)
    val signalText = if (history.size < 20) "WAIT" else "WEAK SIGNAL"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        CardPanel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SIGNAL COMMAND", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text(signalText, color = signalColor, fontWeight = FontWeight.Black, fontSize = 17.sp)
            }
            Text(if (history.size < 20) "Add ${20-history.size} more spins for baseline analysis" else "No verified FON trigger yet • observe only", color = Red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("FON signals stay inactive until source rules are verified. Signal labels are not win guarantees.", color = Color.LightGray, fontSize = 8.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Metric("SPINS", history.size.toString(), Modifier.weight(1f))
            Metric("RED", reds.toString(), Modifier.weight(1f))
            Metric("BLACK", blacks.toString(), Modifier.weight(1f))
            Metric("ZERO", zeros.toString(), Modifier.weight(1f))
        }
        CardPanel {
            Text("ALL OUTSIDE STRATEGIES", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            OutcomeRows(outside.filter { it.label in setOf("RED", "BLACK", "ODD", "EVEN", "LOW 1–18", "HIGH 19–36") })
            Text("DOZENS & COLUMNS", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            OutcomeRows(outside.filter { it.label.startsWith("DOZEN") || it.label.startsWith("COLUMN") })
        }
        CardPanel {
            Text("INSIDE NUMBER CANDIDATES", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            OutcomeRows(insideNumbers)
            Text("SPECIAL / WHEEL NEIGHBOURS", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            Text(if (history.isEmpty()) "No latest result" else "Latest ${history.last()} • ${neighbours.joinToString(" • ")}", color = White, fontSize = 10.sp)
            Text("FON special-number groups are listed in the FON section below.", color = Color(0xFFFF9800), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        CardPanel {
            Text("FON STRATEGY • NUMBER GROUPS", color = Gold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text("Group hits from your entered results • last 12 spins shown separately", color = Color.LightGray, fontSize = 8.sp)
            FonAnalysis.groupStats(history).forEach { g ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name, color = White, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        Text(g.numbers.joinToString(" • "), color = Red, fontSize = 9.sp)
                    }
                    Text("${g.recentHits}/12 recent • ${g.hits} total", color = Red, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text("FON OUTSIDE BET PATTERN CHECK", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            Text("Recent 12-spin outside-bet ranking", color = Color.LightGray, fontSize = 8.sp)
            OutcomeRows(FonAnalysis.outsidePatternCandidates(history).take(6))
            Text("DETECTED PATTERNS", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            val patternChecks = remember(history) { FonAnalysis.patternChecklistStatus(history) }
            patternChecks.forEach { (patternName, matchingGroups) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(patternName, color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(if (matchingGroups.isEmpty()) "NOT DETECTED" else "DETECTED", color = if (matchingGroups.isEmpty()) Color.LightGray else Color(0xFFFF9800), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                if (matchingGroups.isNotEmpty()) Text(matchingGroups.joinToString(" • "), color = Red, fontSize = 8.sp)
            }
            Text("IMPORTANT: Pattern triggers are provisional model-defined interpretations, not verified original FON lesson rules. Outside rankings describe recent history only; they do not predict an independent next spin.", color = Color.LightGray, fontSize = 8.sp)
        }
        CardPanel {
            Text("INSIDE BET • STRAIGHT NUMBERS ONLY", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            Text("Choose a group size. Every listed pocket is a separate straight-up bet; ₹10 minimum per number is a suggested tracking stake.", color = Color.LightGray, fontSize = 8.sp)
            listOf(1, 3, 4, 5, 6).forEach { count ->
                Text("TOP $count STRAIGHT ${if (count == 1) "NUMBER" else "NUMBERS"}", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                OutcomeRows(FonAnalysis.straightCandidates(history, count))
            }
            Text("Straight-up payout: 35:1 profit (36x total return). Candidate order is historical frequency only; it is not a prediction or guarantee.", color = Color.LightGray, fontSize = 8.sp)
        }
        CardPanel {
            Text("RECENT RESULTS", color = Gold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            Text(if (history.isEmpty()) "No spins entered" else history.takeLast(15).asReversed().joinToString(" • "), color = White, fontSize = 9.sp)
        }
    }
}

@Composable private fun AnalysisScreen(history: List<Int>) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Section("ALL-OUTCOME ANALYSIS & CANDIDATES") {
            Text("${history.size} recorded spins. Candidate rankings use only your entered history. They are descriptive, not reliable forecasts of an independent next spin.", color = Color.LightGray, fontSize = 11.sp)
        }
        Section("OUTSIDE • RED / BLACK / ODD / EVEN / HIGH / LOW") {
            OutcomeRows(BetAnalysis.rankedOutside(history).filter { it.label in setOf("RED", "BLACK", "ODD", "EVEN", "LOW 1–18", "HIGH 19–36") })
            Text("Each category covers 18 of 37 pockets (48.65% theoretical coverage); zero loses these even-money bets.", color = Color.LightGray, fontSize = 10.sp)
        }
        Section("DOZENS & COLUMNS • RANKED CANDIDATES") {
            OutcomeRows(BetAnalysis.rankedOutside(history).filter { it.label.startsWith("DOZEN") || it.label.startsWith("COLUMN") })
            Text("Each dozen/column covers 12 of 37 pockets (32.43% theoretical coverage).", color = Color.LightGray, fontSize = 10.sp)
        }
        Section("ZERO / GREEN") {
            OutcomeRows(BetAnalysis.outside(history).filter { it.label == "ZERO" })
            Text("Single-zero coverage: 1 of 37 pockets (2.70%).", color = Color.LightGray, fontSize = 10.sp)
        }
        Section("INSIDE • STRAIGHT NUMBER CANDIDATES • TOP 3") { OutcomeRows(BetAnalysis.candidateNumbers(history, 3)) }
        Section("INSIDE • STRAIGHT NUMBER CANDIDATES • TOP 5") { OutcomeRows(BetAnalysis.candidateNumbers(history, 5)) }
        Section("INSIDE • STRAIGHT NUMBER CANDIDATES • TOP 10") { OutcomeRows(BetAnalysis.candidateNumbers(history, 10)) }
        listOf(2 to "SPLIT", 3 to "STREET", 4 to "CORNER", 6 to "SIX-LINE").forEach { (size, label) ->
            Section("INSIDE • $label CANDIDATES • TOP 10") {
                OutcomeRows(BetAnalysis.inside(history, size, 10))
                Text("Ranks historical coverage of this bet shape; it does not predict the next result.", color = Color.LightGray, fontSize = 10.sp)
            }
        }
        Section("EUROPEAN WHEEL-NEIGHBOUR CANDIDATES") {
            Text(if (history.isEmpty()) "Enter at least one result." else "Latest result ${history.last()}; two pockets on each side: ${BetAnalysis.neighbors(history).joinToString(" • ")}", color = White)
        }
        Section("SIGNAL STATUS") {
            Text(if (history.size < 20) "WAIT • Enter more history for the 20-spin descriptive baseline." else "ANALYSIS READY • Candidate lists are ranked from history; no statistically validated predictive edge is established.", color = Gold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text("FON-specific signals remain unavailable until the exact FON rules are supplied and tested. Roulette outcomes are independent; no hit-rate guarantee is made.", color = Color.LightGray, fontSize = 10.sp)
        }
    }
}

@Composable private fun BacktestScreen(history: List<Int>) {
    val report = remember(history) { BetAnalysis.backtestTopNumbers(history, 5, 20) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Section("CHRONOLOGICAL WALK-FORWARD BACKTEST") {
            Text("Baseline experiment only: after at least 20 prior spins, rank numbers by frequency in the preceding 20 and test whether the next spin is in the top five. No future data is used to form each selection.", color = Color.LightGray, fontSize = 11.sp)
            Text("Tested spins: ${report.tested} • Hits: ${report.hits} • Hit rate: ${if (report.tested == 0) "—" else String.format(Locale.US, "%.2f%%", report.rate)}", color = Gold, fontWeight = FontWeight.Bold)
            Text("Random top-five reference: 5/37 = 13.51% per spin. This backtest is descriptive and is not evidence of a reliable betting edge.", color = Color.LightGray, fontSize = 10.sp)
        }
        Section("BACKTEST LIMITATIONS") { Text("This is one simple frequency baseline, not a FON strategy. It does not include staking, bankroll, table limits, or profit validation. Use an untouched holdout set for a final assessment.", color = White, fontSize = 11.sp) }
    }
}

@Composable private fun DataScreen(history: List<Int>, onImport: () -> Unit, onExport: () -> Unit, onClear: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Section("LOCAL HISTORY") { Text("${history.size} spins saved on this device.", color = White); Text("Manual/CSV history is kept locally. No casino provider API is connected.", color = Color.LightGray, fontSize = 11.sp) }
        Section("CSV DATA") {
            Button(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("IMPORT CSV") }
            OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth(), enabled = history.isNotEmpty()) { Text("EXPORT CSV") }
            Text("Import accepts comma, semicolon, tab or line-separated values containing roulette numbers 0–36. Import replaces the current history only after confirmation.", color = Color.LightGray, fontSize = 10.sp)
        }
        Section("DATA SOURCE") { Text("Manual entry and CSV import are available. Simulator feed and live provider integrations are not connected; provider selector is informational only.", color = White, fontSize = 11.sp) }
        Section("DANGER ZONE") { OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth(), enabled = history.isNotEmpty()) { Text("DELETE ALL HISTORY", color = Color(0xFFFF7777)) } }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Delete all history?") }, text = { Text("This permanently clears the locally saved spin history.") }, confirmButton = { TextButton(onClick = { onClear(); confirmClear = false }) { Text("DELETE") } }, dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("CANCEL") } })
}

@Composable private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    CardPanel { Text(title, color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp); content() }
}

@Composable private fun OutcomeRows(rows: List<OutcomeStat>) {
    if (rows.isEmpty()) { Text("No results yet", color = Color.LightGray, fontSize = 11.sp); return }
    rows.forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(row.label, color = White, fontSize = 10.sp, modifier = Modifier.weight(1f)); Text("${row.hits}/${row.total} • ${String.format(Locale.US, "%.1f", row.rate)}%", color = Gold, fontSize = 10.sp) } }
}

@Composable private fun ProviderPicker(value: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text("DATA SOURCE: $value", color = Gold, fontSize = 11.sp) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf("MANUAL ENTRY", "CSV IMPORT", "SIMULATION (NOT CONNECTED)", "LIVE PROVIDER (NOT CONNECTED)").forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { onPick(item); open = false }) }
        }
    }
}

@Composable private fun CardPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) { Column(Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp), content = content) }
}
@Composable private fun Metric(label: String, value: String, modifier: Modifier) { Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel)) { Column(Modifier.padding(7.dp)) { Text(label, color = Color.LightGray, fontSize = 9.sp); Text(value, color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold) } } }
@Composable private fun PocketButton(n: Int, modifier: Modifier = Modifier, onClick: () -> Unit) { val c = when (RouletteMath.color(n)) { "GREEN" -> Green; "RED" -> Red; else -> Color(0xFF24272B) }; Box(modifier.padding(vertical = 2.dp).background(c, RoundedCornerShape(6.dp)).clickable { onClick() }.heightIn(min = 32.dp), contentAlignment = Alignment.Center) { Text(n.toString(), color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp) } }


private fun parseRouletteCsv(raw: String): List<Int> {
    val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    if (lines.isEmpty()) return emptyList()
    val delimiter = listOf(',', ';', '\t').maxByOrNull { d -> lines.first().count { it == d } } ?: ','
    val header = lines.first().split(delimiter).map { it.trim().trim('"').lowercase(Locale.US) }
    val numberColumn = header.indexOfFirst { it == "number" || it == "result" || it == "pocket" || it == "winning_number" }
    val hasHeader = numberColumn >= 0 || header.any { it in setOf("spin_index", "index", "color", "colour") }
    val dataLines = if (hasHeader) lines.drop(1) else lines
    return dataLines.mapNotNull { line ->
        val fields = line.split(delimiter).map { it.trim().trim('"') }
        val candidate = if (numberColumn >= 0 && numberColumn < fields.size) fields[numberColumn].toIntOrNull()
            else fields.firstNotNullOfOrNull { it.toIntOrNull() }
        candidate?.takeIf { RouletteMath.isValid(it) }
    }
}
