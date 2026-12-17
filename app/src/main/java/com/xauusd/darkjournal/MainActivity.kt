
package com.xauusd.darkjournal
import android.content.Context
import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.RoundedCornerShape

data class Trade(
    val date: String,
    val direction: String,
    val setup: String,
    val result: String,
    val entry: String,
    val stopLoss: String,
    val target: String,
    val pnl: Double,
    val notes: String,
    val lotSize: String = "0.01",
    val exitPrice: String = "",
    val screenshotPath: String? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themePrefs = remember {
                getSharedPreferences("gold_journal_login", MODE_PRIVATE)
            }
            var themeMode by remember {
                mutableStateOf(themePrefs.getString("theme_mode", "system") ?: "system")
            }

            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }

            val colorScheme = if (darkTheme) {
                androidx.compose.material3.darkColorScheme(
                    primary = Color(0xFF4CAF50),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF1B5E20),
                    secondary = Color(0xFFFFB74D),
                    onSecondary = Color(0xFF1A1A1A),
                    tertiary = Color(0xFF4FC3F7),
                    surface = Color(0xFF121212),
                    surfaceVariant = Color(0xFF1E1E1E),
                    onSurfaceVariant = Color(0xFFB0B0B0),
                    background = Color(0xFF0A0A0A)
                )
            } else {
                androidx.compose.material3.lightColorScheme(
                    primary = Color(0xFF1B5E20),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFA5D6A7),
                    secondary = Color(0xFFF57C00),
                    onSecondary = Color.White,
                    tertiary = Color(0xFF0277BD),
                    surface = Color(0xFFFFFBF5),
                    surfaceVariant = Color(0xFFF0F0EC),
                    onSurfaceVariant = Color(0xFF49454F),
                    background = Color(0xFFFAFAF7)
                )
            }

            MaterialTheme(colorScheme = colorScheme) {
                val loginPrefs = remember {
                    getSharedPreferences("gold_journal_login", MODE_PRIVATE)
                }
                var loggedIn by remember {
                    mutableStateOf(loginPrefs.getBoolean("logged_in", false))
                }

                if (loggedIn) {
                    GoldJournalScreen(
                        context = applicationContext,
                        onLogout = {
                            loginPrefs.edit().putBoolean("logged_in", false).apply()
                            loggedIn = false
                        },
                        currentThemeMode = themeMode,
                        onThemeModeChange = { newMode ->
                            themeMode = newMode
                            themePrefs.edit().putString("theme_mode", newMode).apply()
                        }
                    )
                } else {
                    GoldJournalLogin(
                        context = applicationContext,
                        onLoginSuccess = {
                            loginPrefs.edit().putBoolean("logged_in", true).apply()
                            loggedIn = true
                        },
                        currentThemeMode = themeMode,
                        onThemeModeChange = { newMode ->
                            themeMode = newMode
                            themePrefs.edit().putString("theme_mode", newMode).apply()
                        }
                    )
                }
            }
        }
    }
}
@Composable
fun MiniEquityCurve(
    trades: List<Trade>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val closed = trades
        .filter { it.result != "Open" }
        .sortedBy { it.date }

    if (closed.size < 2) return

    var cumulative = 0.0
    val series = closed.map { t ->
        cumulative += t.pnl
        cumulative
    }

    val maxVal = series.maxOrNull() ?: 0.0
    val rawMin = series.minOrNull() ?: 0.0
    val minVal = if (rawMin < 0.0) rawMin else 0.0
    val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 4f

        fun xAt(i: Int): Float =
            pad + (w - pad * 2) * i / (series.size - 1).toFloat()

        fun yAt(v: Double): Float {
            val norm = ((v - minVal) / range).toFloat()
            return h - pad - norm * (h - pad * 2)
        }

        val path = Path()
        series.forEachIndexed { i, v ->
            val x = xAt(i)
            val y = yAt(v)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.5f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )

        val lastX = xAt(series.size - 1)
        val lastY = yAt(series.last())
        drawCircle(color = lineColor, radius = 4f, center = androidx.compose.ui.geometry.Offset(lastX, lastY))
    }
}
private enum class JournalTab(val label: String) {
    Dashboard("Dashboard"),
    AddTrade("Add"),
    History("History"),
    Settings("Settings")
}

@Composable
fun GoldJournalScreen(
    context: Context,
    onLogout: () -> Unit,
    currentThemeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {}
) {
    val prefs = remember {
        context.getSharedPreferences("gold_journal", Context.MODE_PRIVATE)
    }

    val dao = remember { AppDatabase.get(context).tradeDao() }
    val tradesFlow = remember { dao.observeAll() }
    val tradesEntities by tradesFlow.collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        migrateFromSharedPreferences(context, dao)
    }

    val trades = remember { mutableStateListOf<Trade>() }
    LaunchedEffect(tradesEntities) {
        trades.clear()
        trades.addAll(tradesEntities.map { it.toTrade() })
    }

    val scope = rememberCoroutineScope()

    var accountBalance by remember {
        mutableStateOf(prefs.getString("account_balance", "") ?: "")
    }
    var riskPercent by remember {
        mutableStateOf(prefs.getString("risk_percent", "1.0") ?: "1.0")
    }
    var pendingDeleteIndex by remember { mutableStateOf<Int?>(null) }
    var selectedTab by remember { mutableStateOf(JournalTab.Dashboard) }

    BackHandler(enabled = selectedTab != JournalTab.Dashboard) {
        selectedTab = JournalTab.Dashboard
    }
    var direction by remember { mutableStateOf("Sell") }
    var setup by remember { mutableStateOf("4H Breakout") }
    var result by remember { mutableStateOf("Win") }

    var entry by remember { mutableStateOf("") }
    var stopLoss by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var lotSize by remember { mutableStateOf("0.01") }
    var exitPrice by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf("") }
    var screenshotPath by remember { mutableStateOf<String?>(null) }
    var viewingImage by remember { mutableStateOf<String?>(null) }

    fun importScreenshot(uri: android.net.Uri): String? {
        return try {
            val dir = java.io.File(context.filesDir, "screenshots").apply { mkdirs() }
            val file = java.io.File(dir, "shot_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            file.absolutePath
        } catch (e: Exception) {
            message = "Could not import screenshot: ${e.localizedMessage}"
            null
        }
    }

    val screenshotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val path = importScreenshot(uri)
            if (path != null) screenshotPath = path
        }
    }

    val entryValue = entry.toDoubleOrNull()
    val stopValue = stopLoss.toDoubleOrNull()
    val targetValue = target.toDoubleOrNull()
    val lots = lotSize.toDoubleOrNull()

// Assumes 1 standard XAUUSD lot = 100 troy ounces.
    val contractSize = 100.0

    val riskDistance = if (
        entryValue != null && stopValue != null
    ) {
        if (direction == "Buy") entryValue - stopValue
        else stopValue - entryValue
    } else null

    val rewardDistance = if (
        entryValue != null && targetValue != null
    ) {
        if (direction == "Buy") targetValue - entryValue
        else entryValue - targetValue
    } else null

    val riskUsd = if (
        riskDistance != null && riskDistance > 0 &&
        lots != null && lots > 0
    ) riskDistance * lots * contractSize else null

    val rewardUsd = if (
        rewardDistance != null && rewardDistance > 0 &&
        lots != null && lots > 0
    ) rewardDistance * lots * contractSize else null

    val riskRewardRatio = if (
        riskUsd != null && riskUsd > 0 && rewardUsd != null
    ) rewardUsd / riskUsd else null

    val rewardPercent = riskRewardRatio?.times(100.0)

    val estimatedPnl = if (
        entryValue != null &&
        exitPrice.toDoubleOrNull() != null &&
        lots != null && lots > 0
    ) {
        val exitValue = exitPrice.toDouble()
        val priceMove = if (direction == "Buy") {
            exitValue - entryValue
        } else {
            entryValue - exitValue
        }
        priceMove * lots * contractSize
    } else null
    val balanceValue = accountBalance.toDoubleOrNull()
    val riskPercentValue = riskPercent.toDoubleOrNull()

    val riskAmountUsd = if (balanceValue != null && riskPercentValue != null && riskPercentValue > 0)
        balanceValue * riskPercentValue / 100.0
    else null

    val suggestedLotSize = if (
        riskAmountUsd != null &&
        entryValue != null &&
        stopValue != null &&
        riskDistance != null &&
        riskDistance > 0
    ) {
        riskAmountUsd / (riskDistance * contractSize)
    } else null

    var pendingRestore by remember { mutableStateOf<List<Trade>?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val tradeArray = JSONArray()

                trades.forEach { trade ->
                    tradeArray.put(
                        JSONObject().apply {
                            put("date", trade.date)
                            put("direction", trade.direction)
                            put("setup", trade.setup)
                            put("result", trade.result)
                            put("entry", trade.entry)
                            put("stopLoss", trade.stopLoss)
                            put("target", trade.target)
                            put("pnl", trade.pnl)
                            put("notes", trade.notes)
                            put("lotSize", trade.lotSize)
                            put("exitPrice", trade.exitPrice)
                            put("screenshotPath", trade.screenshotPath ?: "")
                        }
                    )
                }

                val backup = JSONObject().apply {
                    put("format", "XAUUSD_GOLD_JOURNAL")
                    put("version", 1)
                    put("trades", tradeArray)
                }

                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(backup.toString(2).toByteArray(Charsets.UTF_8))
                } ?: throw Exception("Could not open the selected file.")

                message = "Backup exported successfully."
            } catch (e: Exception) {
                message = "Export failed: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: throw Exception("Could not read the selected file.")

                val array = if (json.trimStart().startsWith("[")) {
                    JSONArray(json)
                } else {
                    val backup = JSONObject(json)

                    if (backup.optString("format") != "XAUUSD_GOLD_JOURNAL") {
                        throw Exception("This is not a Gold Journal backup.")
                    }

                    backup.getJSONArray("trades")
                }

                val restoredTrades = mutableListOf<Trade>()

                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)

                    restoredTrades.add(
                        Trade(
                            date = obj.getString("date"),
                            direction = obj.getString("direction"),
                            setup = obj.getString("setup"),
                            result = obj.getString("result"),
                            entry = obj.optString("entry"),
                            stopLoss = obj.optString("stopLoss"),
                            target = obj.optString("target"),
                            pnl = obj.getDouble("pnl"),                       // ← ADD THIS
                            notes = obj.optString("notes"),
                            lotSize = obj.optString("lotSize", "0.01"),
                            exitPrice = obj.optString("exitPrice", ""),
                            screenshotPath = obj.optString("screenshotPath", "")
                                .takeIf { it.isNotBlank() }
                        )
                    )
                }

                pendingRestore = restoredTrades
                message = "Backup loaded. Confirm before replacing your trades."
            } catch (e: Exception) {
                message = "Restore failed: ${e.localizedMessage ?: "Invalid backup file"}"
            }
        }
    }

    val closedTrades = trades.filter { it.result != "Open" }
    val wins = closedTrades.count { it.result == "Win" }
    val losses = closedTrades.count { it.result == "Loss" }
    val netPnl = closedTrades.sumOf { it.pnl }
    val grossProfit = closedTrades.filter { it.pnl > 0 }.sumOf { it.pnl }
    val grossLoss = -closedTrades.filter { it.pnl < 0 }.sumOf { it.pnl }
    val winRate = if (closedTrades.isEmpty()) 0.0
    else wins * 100.0 / closedTrades.size
    val profitFactor = when {
        grossLoss > 0 -> grossProfit / grossLoss
        grossProfit > 0 -> Double.POSITIVE_INFINITY
        else -> 0.0
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                JournalTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(Icons.Filled.Home, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── App header bar ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedTab != JournalTab.Dashboard) {
                        IconButton(onClick = { selectedTab = JournalTab.Dashboard }) {
                            Text("←", style = MaterialTheme.typography.headlineSmall)
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.primary,
                                androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "D",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "D-MARKET",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Text(
                            "Trading Journal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            when (selectedTab) {

                // ---------- DASHBOARD ----------
                JournalTab.Dashboard -> {
                    ResponsiveBody {

                        // ── Greeting header (time-aware + contextual) ──
                        val greeting = when (java.util.Calendar.getInstance()
                            .get(java.util.Calendar.HOUR_OF_DAY)) {
                            in 5..11 -> "Good morning ☀️"
                            in 12..16 -> "Good afternoon 🌤"
                            in 17..21 -> "Good evening 🌆"
                            else -> "Late night grind 🌙"
                        }

                        val subMessage = when {
                            closedTrades.isEmpty() ->
                                "Log your first trade to start tracking"

                            netPnl > 0 ->
                                "You're up $%.2f — keep it green 🟢".format(Locale.US, netPnl)

                            netPnl < 0 ->
                                "Down $%.2f — time to refocus 🎯".format(Locale.US, -netPnl)

                            else -> "Flat — stay disciplined"
                        }

                        Column {
                            Text(
                                greeting,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                subMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // ── Quick actions ──
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuickActionChip(
                                emoji = "➕",
                                label = "New trade",
                                onClick = { selectedTab = JournalTab.AddTrade },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionChip(
                                emoji = "📋",
                                label = "History",
                                onClick = { selectedTab = JournalTab.History },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // ── Hero Net P/L card ──
                        NetPnlHeroCard(
                            netPnl = netPnl,
                            trades = closedTrades
                        )

                        // ── Two mini stat cards ──
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MiniStatCard(
                                emoji = "🎯",
                                label = "Win rate",
                                value = "%.1f%%".format(Locale.US, winRate),
                                sub = "$wins W · $losses L",
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatCard(
                                emoji = "📊",
                                label = "Profit factor",
                                value = if (profitFactor.isInfinite()) "∞"
                                else "%.2f".format(Locale.US, profitFactor),
                                sub = "Net $%.2f".format(Locale.US, netPnl),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // ── Performance by setup ──
                        Text(
                            "PERFORMANCE BY SETUP",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        listOf("4H Breakout", "Retest", "Other").forEach { name ->
                            val group = closedTrades.filter { it.setup == name }
                            val groupWins = group.count { it.result == "Win" }
                            val groupRate = if (group.isEmpty()) 0.0
                            else groupWins * 100.0 / group.size
                            val groupNetPnl = group.sumOf { it.pnl }

                            SetupPerformanceRow(
                                setupName = name,
                                tradeCount = group.size,
                                winRate = groupRate,
                                netPnl = groupNetPnl
                            )
                        }

                        // ── Trading Calendar Heatmap ──
                        TradingCalendarHeatmap(trades = trades)

                        Spacer(Modifier.height(8.dp))
                    }
                }

                JournalTab.Settings -> {
                    ResponsiveBody {
                        Text(
                            "Settings",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )

                        SectionCard(title = "Backup & Restore", emoji = "💾") {
                            Button(
                                onClick = {
                                    val timestamp =
                                        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportLauncher.launch("DMarket_Backup_$timestamp.json")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("📤 Export Backup")
                            }
                            OutlinedButton(
                                onClick = {
                                    restoreLauncher.launch(
                                        arrayOf("application/json", "text/plain", "*/*")
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("📥 Restore from Backup")
                            }
                        }
                        SectionCard(title = "Trading Settings", emoji = "⚖️") {
                            OutlinedTextField(
                                value = accountBalance,
                                onValueChange = {
                                    accountBalance = it
                                    prefs.edit().putString("account_balance", it).apply()
                                },
                                label = { Text("Account balance (USD)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = riskPercent,
                                onValueChange = {
                                    riskPercent = it
                                    prefs.edit().putString("risk_percent", it).apply()
                                },
                                label = { Text("Risk per trade (%)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Used to suggest lot size on the Add Trade screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SectionCard(title = "Appearance", emoji = "🎨") {
                            Text(
                                "Theme",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "system" to "System",
                                    "light" to "Light",
                                    "dark" to "Dark"
                                ).forEach { (value, label) ->
                                    FilterChip(
                                        selected = currentThemeMode == value,
                                        onClick = { onThemeModeChange(value) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Text(
                                "Override your device theme",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // ── NEW: Account section with logout ──
                        SectionCard(title = "Account", emoji = "👤") {
                            OutlinedButton(
                                onClick = onLogout,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFC62828)
                                )
                            ) {
                                Text("🚪 Log out")
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        Text(
                            "D-Market v1.0 · Data stored locally on this device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                JournalTab.AddTrade -> {
                    ResponsiveBody {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (editingIndex == null) "New Trade" else "Edit Trade",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                            if (editingIndex != null) {
                                TextButton(
                                    onClick = {
                                        editingIndex = null
                                        entry = ""
                                        stopLoss = ""
                                        target = ""
                                        notes = ""
                                        lotSize = "0.01"
                                        exitPrice = ""
                                        result = "Open"
                                        screenshotPath = null
                                        message = ""
                                        selectedTab = JournalTab.History
                                    }
                                ) {
                                    Text("Cancel")
                                }
                            }
                        }

                        // ── Section: Direction & Setup ──
                        SectionCard(title = "Trade setup", emoji = "⚙️") {
                            Text("Direction", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Buy", "Sell").forEach {
                                    FilterChip(
                                        selected = direction == it,
                                        onClick = { direction = it },
                                        label = { Text(it) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Text("Setup", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("4H Breakout", "Retest", "Other").forEach {
                                    FilterChip(
                                        selected = setup == it,
                                        onClick = { setup = it },
                                        label = {
                                            Text(
                                                it,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Text("Outcome", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Open", "Win", "Loss", "Breakeven").forEach {
                                    FilterChip(
                                        selected = result == it,
                                        onClick = { result = it },
                                        label = {
                                            Text(
                                                it,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // ── Section: Prices ──
                        SectionCard(title = "Prices & size", emoji = "💰") {
                            OutlinedTextField(
                                value = entry,
                                onValueChange = { entry = it },
                                label = { Text("Entry price") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = stopLoss,
                                onValueChange = { stopLoss = it },
                                label = { Text("Stop-loss") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = target,
                                onValueChange = { target = it },
                                label = { Text("Take-profit") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = lotSize,
                                onValueChange = { lotSize = it },
                                label = { Text("Lot size") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                        // ── Risk sizing card ──
                        if (riskAmountUsd != null && suggestedLotSize != null) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                )
                            ) {
                                Column(
                                    Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "RISK-BASED SIZING",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Risking ${riskPercentValue?.let { "%.1f".format(Locale.US, it) } ?: "—"}%",
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            "$%.2f".format(Locale.US, riskAmountUsd),
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.2f)
                                    )
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                "Suggested lot size",
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Text(
                                                "%.2f lots".format(Locale.US, suggestedLotSize),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                lotSize = "%.2f".format(Locale.US, suggestedLotSize)
                                            }
                                        ) {
                                            Text("Use this")
                                        }
                                    }
                                }
                            }
                        }

                        // ── Live R:R card ──
                        if (riskUsd != null || rewardUsd != null) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Column(
                                    Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "LIVE CALCULATOR",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    if (riskUsd != null) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Risk",
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                "$%.2f".format(Locale.US, riskUsd),
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                    if (rewardUsd != null) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Reward",
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                "$%.2f".format(Locale.US, rewardUsd),
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                    if (riskRewardRatio != null) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                                                alpha = 0.2f
                                            )
                                        )
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Risk : Reward",
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                "1 : %.2f".format(Locale.US, riskRewardRatio),
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ── Section: Result ──
                        if (result != "Open") {
                            SectionCard(title = "Result", emoji = "📊") {
                                OutlinedTextField(
                                    value = exitPrice,
                                    onValueChange = { exitPrice = it },
                                    label = { Text("Exit price") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                if (estimatedPnl != null) {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (estimatedPnl >= 0)
                                                Color(0xFF2E7D32).copy(alpha = 0.15f)
                                            else
                                                Color(0xFFC62828).copy(alpha = 0.15f)
                                        )
                                    ) {
                                        Column(Modifier.padding(12.dp).fillMaxWidth()) {
                                            Text(
                                                "AUTO-CALCULATED P/L",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                (if (estimatedPnl >= 0) "+" else "") + "$%.2f".format(Locale.US, estimatedPnl),
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = if (estimatedPnl >= 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        "Enter entry, exit, and lot size to auto-calculate P/L",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // ── Section: Notes & screenshot ──
                        SectionCard(title = "Notes & screenshot", emoji = "📝") {
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Volume, RSI, notes") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { screenshotLauncher.launch("image/*") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (screenshotPath == null) "📷 Attach image" else "🔄 Replace image")
                                }
                                if (screenshotPath != null) {
                                    TextButton(onClick = { screenshotPath = null }) {
                                        Text("Remove")
                                    }
                                }
                            }
                            if (screenshotPath != null) {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    AsyncImage(
                                        model = java.io.File(screenshotPath!!),
                                        contentDescription = "Trade screenshot",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                }
                            }
                        }

                        // ── Save button ──
                        Button(
                            onClick = {
                                val computedPnl = estimatedPnl ?: 0.0

                                if (
                                    entry.toDoubleOrNull() == null ||
                                    lotSize.toDoubleOrNull() == null ||
                                    lotSize.toDouble() <= 0
                                ) {
                                    message = "Enter a valid entry price and lot size."
                                } else if (result != "Open" && exitPrice.toDoubleOrNull() == null) {
                                    message = "Enter an exit price to auto-calculate P/L."
                                } else {
                                    val editIdx = editingIndex
                                    val trade = Trade(
                                        date = if (editIdx != null) {
                                            trades[editIdx].date
                                        } else {
                                            SimpleDateFormat(
                                                "yyyy-MM-dd HH:mm",
                                                Locale.getDefault()
                                            ).format(Date())
                                        },
                                        direction = direction,
                                        setup = setup,
                                        result = result,
                                        entry = entry,
                                        stopLoss = stopLoss,
                                        target = target,
                                        pnl = computedPnl,
                                        notes = notes,
                                        lotSize = lotSize,
                                        exitPrice = exitPrice,
                                        screenshotPath = screenshotPath
                                    )
                                    if (editIdx != null) {
                                        val existingId = tradesEntities.getOrNull(editIdx)?.id ?: 0L
                                        scope.launch {
                                            dao.update(trade.toEntity(existingId))
                                        }
                                        message = "Trade updated successfully."
                                    } else {
                                        scope.launch {
                                            dao.insert(trade.toEntity())
                                        }
                                        message = "Trade saved on this device."
                                    }
                                    entry = ""
                                    stopLoss = ""
                                    target = ""
                                    notes = ""
                                    lotSize = "0.01"
                                    exitPrice = ""
                                    editingIndex = null
                                    result = "Open"
                                    selectedTab = JournalTab.History
                                    screenshotPath = null
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                if (editingIndex == null) "💾 Save Trade" else "💾 Update Trade",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (message.isNotBlank()) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                )
                            ) {
                                Text(
                                    message,
                                    modifier = Modifier.padding(12.dp),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
                // ---------- HISTORY ----------
                JournalTab.History -> {
                    ResponsiveBody(spacing = 12.dp) {
                        Text(
                            "Trade History",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )

                        if (trades.isEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    Modifier.padding(24.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("📭", style = MaterialTheme.typography.displayMedium)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "No trades yet",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "Tap New to log your first trade",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            trades.forEachIndexed { index, trade ->
                                TradeCard(
                                    trade = trade,
                                    onClick = {
                                        editingIndex = index
                                        direction = trade.direction
                                        setup = trade.setup
                                        result = trade.result
                                        entry = trade.entry
                                        stopLoss = trade.stopLoss
                                        target = trade.target
                                        screenshotPath = trade.screenshotPath
                                        notes = trade.notes
                                        lotSize = trade.lotSize
                                        exitPrice = trade.exitPrice
                                        message = "Editing trade from ${trade.date}."
                                        selectedTab = JournalTab.AddTrade
                                    },
                                    onDelete = {
                                        pendingDeleteIndex = index
                                    }
                                )
                            }
                        }
                    }
                }   // close HISTORY
            }}
            pendingRestore?.let { restoredTrades ->
                AlertDialog(
                    onDismissRequest = {
                        pendingRestore = null
                    },
                    title = {
                        Text("Restore backup?")
                    },
                    text = {
                        Text(
                            "This backup contains ${restoredTrades.size} trades. " +
                                    "Restoring it will replace all trades currently on this device. " +
                                    "Export your current trades first if you want to keep them."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    dao.deleteAll()
                                    restoredTrades.forEach { t ->
                                        dao.insert(t.toEntity())
                                    }
                                }
                                pendingRestore = null
                                message = "Backup restored successfully."
                            }
                        ) {
                            Text("Replace trades")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                pendingRestore = null
                            }
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }

        viewingImage?.let { path ->
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { viewingImage = null }
            ) {
                Card {
                    AsyncImage(
                        model = java.io.File(path),
                        contentDescription = "Screenshot",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 500.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                }
            }
        }
            pendingDeleteIndex?.let { idx ->
                    AlertDialog(
                        onDismissRequest = { pendingDeleteIndex = null },
                        title = { Text("Delete this trade?") },
                        text = {
                            if (idx in trades.indices) {
                                Text(
                                    "This will permanently remove the ${trades[idx].direction} ${trades[idx].setup} trade from ${trades[idx].date}. This cannot be undone."
                                )
                            } else {
                                Text("This trade no longer exists.")
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val entity = tradesEntities.getOrNull(idx)
                                    if (entity != null) {
                                        scope.launch {
                                            dao.delete(entity)
                                        }
                                        message = "Trade deleted."
                                    } else {
                                        message = "Trade no longer exists."
                                    }
                                    pendingDeleteIndex = null
                                }
                            ) {
                                Text("Delete", color = Color(0xFFC62828))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingDeleteIndex = null }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
        }
    }

@Composable
fun NetPnlHeroCard(netPnl: Double, trades: List<Trade>) {
    val positive = netPnl >= 0
    val gradient = if (positive) {
        androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFF0F9D58), Color(0xFF4CAF50), Color(0xFF8BC34A))
        )
    } else {
        androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFFB71C1C), Color(0xFFE53935), Color(0xFFFF7043))
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = gradient, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    "NET PROFIT / LOSS",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (netPnl >= 0) "+" else "") + "$%.2f".format(Locale.US, netPnl),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                Color.White.copy(alpha = 0.25f),
                                androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (positive) "▲ PROFIT" else "▼ LOSS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                // Equity curve embedded inside hero
                if (trades.size >= 2) {
                    MiniEquityCurve(
                        trades = trades,
                        lineColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                    )
                } else {
                    Text(
                        "Log 2+ closed trades to see your curve",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniStatCard(
    emoji: String,
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SetupPerformanceRow(
    setupName: String,
    tradeCount: Int,
    winRate: Double,
    netPnl: Double
) {
    val barColor = when {
        winRate >= 60 -> Color(0xFF4CAF50)
        winRate >= 40 -> Color(0xFFFFA726)
        else -> Color(0xFFEF5350)
    }
    val pnlColor = when {
        netPnl > 0 -> Color(0xFF2E7D32)
        netPnl < 0 -> Color(0xFFC62828)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(setupName, style = MaterialTheme.typography.titleSmall)
                Text(
                    "$%.2f".format(Locale.US, netPnl),
                    style = MaterialTheme.typography.titleSmall,
                    color = pnlColor,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = (winRate / 100.0).toFloat().coerceIn(0f, 1f),
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "%.0f%%".format(Locale.US, winRate),
                    style = MaterialTheme.typography.labelMedium,
                    color = barColor,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "$tradeCount trades",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
@Composable
fun QuickActionChip(
    emoji: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    emoji: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(6.dp))
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
            HorizontalDivider()
            content()
        }
    }
}

@Composable
fun TradeCard(trade: Trade, onClick: () -> Unit, onDelete: () -> Unit) {
    val pnlColor = when {
        trade.result == "Open" -> MaterialTheme.colorScheme.onSurfaceVariant
        trade.pnl > 0 -> Color(0xFF2E7D32)
        trade.pnl < 0 -> Color(0xFFC62828)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                if (trade.direction == "Buy") Color(0xFF1B5E20) else Color(0xFFB71C1C),
                                androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            trade.direction.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(trade.setup, style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    if (trade.result == "Open") "OPEN"
                    else (if (trade.pnl >= 0) "+" else "") + "$%.2f".format(Locale.US, trade.pnl),
                    style = MaterialTheme.typography.titleMedium,
                    color = pnlColor,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }

            val rMultiple = tradeRMultiple(trade)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${trade.date} · ${trade.result}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rMultiple != null && trade.result != "Open") {
                    Box(
                        modifier = Modifier
                            .background(
                                if (rMultiple >= 0) Color(0xFF2E7D32).copy(alpha = 0.15f)
                                else Color(0xFFC62828).copy(alpha = 0.15f),
                                androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            (if (rMultiple >= 0) "+" else "") + "%.2fR".format(Locale.US, rMultiple),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = if (rMultiple >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("E ${trade.entry.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                Text("SL ${trade.stopLoss.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                Text("TP ${trade.target.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
            }

            if (trade.screenshotPath != null) {
                AsyncImage(
                    model = java.io.File(trade.screenshotPath),
                    contentDescription = "Screenshot",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }

            if (trade.notes.isNotBlank()) {
                Text(trade.notes, style = MaterialTheme.typography.bodySmall)
            }

            HorizontalDivider()

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onClick) { Text("✏️ Edit") }
                TextButton(onClick = onDelete) { Text("🗑 Delete") }
            }
        }
    }
}
@Composable
fun GoldJournalLogin(
    context: Context,
    onLoginSuccess: () -> Unit,
    currentThemeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {}
) {
    val prefs = remember {
        context.getSharedPreferences(
            "gold_journal_login",
            Context.MODE_PRIVATE
        )
    }

    val savedUsername = prefs.getString("username", null)

    var username by remember { mutableStateOf(savedUsername ?: "") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val usernameFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        if (savedUsername != null) {
            passwordFocusRequester.requestFocus()
        } else {
            usernameFocusRequester.requestFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo badge
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            )
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "D",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "D-MARKET",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                "Your private XAUUSD trading journal",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it
                    message = ""
                },
                label = { Text("Username") },
                leadingIcon = { Text("👤", style = MaterialTheme.typography.bodyLarge) },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(usernameFocusRequester),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { passwordFocusRequester.requestFocus() })
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    message = ""
                },
                label = { Text("Password") },
                leadingIcon = { Text("🔒", style = MaterialTheme.typography.bodyLarge) },
                trailingIcon = {
                    TextButton(onClick = { passwordVisible = !passwordVisible }) {
                        Text(if (passwordVisible) "👁" else "👁‍🗨", style = MaterialTheme.typography.bodyLarge)
                    }
                },
                visualTransformation = if (passwordVisible)
                    androidx.compose.ui.text.input.VisualTransformation.None
                else
                    PasswordVisualTransformation(),
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                })
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    if (savedUsername == null) {
                        if (username.isNotBlank() && password.length >= 6) {
                            prefs.edit()
                                .putString("username", username.trim())
                                .putString("password", password)
                                .putBoolean("logged_in", true)
                                .apply()
                            onLoginSuccess()
                        } else {
                            message = "Choose a username and a password of at least 6 characters."
                        }
                    } else {
                        val correctUsername = username.trim() == savedUsername
                        val correctPassword = password == prefs.getString("password", "")

                        if (correctUsername && correctPassword) {
                            prefs.edit().putBoolean("logged_in", true).apply()
                            onLoginSuccess()
                        } else {
                            message = "Incorrect username or password."
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
            ) {
                Text(
                    if (savedUsername == null) "Create Account" else "Login",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }

            if (message.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⚠️", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (savedUsername == null && message.isBlank()) {
                Text(
                    "First use: create your local username and password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}@Composable
fun ResponsiveBody(
    spacing: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()                                          // ← ADD THIS
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content
        )
    }
}
fun tradeRMultiple(trade: Trade): Double? {
    val entry = trade.entry.toDoubleOrNull() ?: return null
    val stop = trade.stopLoss.toDoubleOrNull() ?: return null
    val riskDistance = if (trade.direction == "Buy") entry - stop else stop - entry
    if (riskDistance <= 0) return null

    val exit = trade.exitPrice.toDoubleOrNull() ?: return null
    val rewardDistance = if (trade.direction == "Buy") exit - entry else entry - exit
    return rewardDistance / riskDistance
}
@Composable
fun TradingCalendarHeatmap(trades: List<Trade>) {
    val calendar = remember { java.util.Calendar.getInstance() }
    var displayedMonth by remember { mutableStateOf(calendar.get(java.util.Calendar.MONTH)) }
    var displayedYear by remember { mutableStateOf(calendar.get(java.util.Calendar.YEAR)) }

    // Group trades by date (yyyy-MM-dd)
    val tradesByDate = remember(trades) {
        trades.groupBy { it.date.take(10) }
    }

    // Compute daily P/L
    val dailyPnl = remember(tradesByDate) {
        tradesByDate.mapValues { (_, dayTrades) ->
            dayTrades.filter { it.result != "Open" }.sumOf { it.pnl }
        }
    }

    val monthName = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )[displayedMonth]

    // Compute calendar grid
    val cal = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.YEAR, displayedYear)
        set(java.util.Calendar.MONTH, displayedMonth)
        set(java.util.Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK) // 1=Sun, 7=Sat
    val daysInMonth = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)

    // Adjust so Monday is column 0 (Mon-Sun layout)
    val startOffset = (firstDayOfWeek + 5) % 7

    // Month totals
    val monthPnl = (1..daysInMonth).sumOf { day ->
        val key = "%04d-%02d-%02d".format(displayedYear, displayedMonth + 1, day)
        dailyPnl[key] ?: 0.0
    }
    val monthWins = (1..daysInMonth).count { day ->
        val key = "%04d-%02d-%02d".format(displayedYear, displayedMonth + 1, day)
        (dailyPnl[key] ?: 0.0) > 0.01
    }
    val monthLosses = (1..daysInMonth).count { day ->
        val key = "%04d-%02d-%02d".format(displayedYear, displayedMonth + 1, day)
        (dailyPnl[key] ?: 0.0) < -0.01
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header
            Text(
                "TRADING CALENDAR",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )

            // Month navigation
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (displayedMonth == 0) {
                        displayedMonth = 11
                        displayedYear -= 1
                    } else {
                        displayedMonth -= 1
                    }
                }) {
                    Text("◀", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "$monthName $displayedYear",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
                IconButton(onClick = {
                    if (displayedMonth == 11) {
                        displayedMonth = 0
                        displayedYear += 1
                    } else {
                        displayedMonth += 1
                    }
                }) {
                    Text("▶", style = MaterialTheme.typography.titleMedium)
                }
            }

            // Weekday headers
            Row(Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                    Text(
                        day,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Calendar grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val totalCells = startOffset + daysInMonth
                val rows = (totalCells + 6) / 7

                for (row in 0 until rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNumber = cellIndex - startOffset + 1

                            if (dayNumber in 1..daysInMonth) {
                                val key = "%04d-%02d-%02d".format(displayedYear, displayedMonth + 1, dayNumber)
                                val pnl = dailyPnl[key]
                                val trades = tradesByDate[key] ?: emptyList()

                                val cellColor = when {
                                    pnl == null -> MaterialTheme.colorScheme.surfaceVariant
                                    pnl > 0.01 -> Color(0xFF4CAF50)
                                    pnl < -0.01 -> Color(0xFFC62828)
                                    else -> Color(0xFFFFA726)
                                }

                                val textColor = when {
                                    pnl == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> Color.White
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(
                                            cellColor,
                                            androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
                                        )
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "$dayNumber",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = textColor,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                        )
                                        if (trades.isNotEmpty() && pnl != null) {
                                            Text(
                                                (if (pnl >= 0) "+" else "") + "%.0f".format(Locale.US, pnl),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = textColor.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Month summary
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Winning days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "$monthWins 🟢",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                }
                Column {
                    Text(
                        "Losing days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "$monthLosses 🔴",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = Color(0xFFC62828)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "Monthly P/L",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        (if (monthPnl >= 0) "+" else "") + "$%.2f".format(Locale.US, monthPnl),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = if (monthPnl >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                }
            }
        }
    }
}