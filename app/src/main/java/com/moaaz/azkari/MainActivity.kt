package com.moaaz.azkari

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moaaz.azkari.data.AzkarRepository
import com.moaaz.azkari.data.AzkariSettings
import com.moaaz.azkari.data.ZikrCategory
import com.moaaz.azkari.data.ZikrItem
import com.moaaz.azkari.ui.AzkariUiState
import com.moaaz.azkari.ui.AzkariViewModel
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private val EmeraldPrimary = Color(0xFF1B5E20)
private val EmeraldLight = Color(0xFF2E7D32)
private val GoldAccent = Color(0xFFD4AF37)

sealed class ScreenRoute {
    data object Home : ScreenRoute()
    data class Reader(val category: ZikrCategory) : ScreenRoute()
    data object Tasbeeh : ScreenRoute()
    data object Moods : ScreenRoute()
    data object AllahNames : ScreenRoute()
    data object CustomAzkar : ScreenRoute()
    data object HabitsStats : ScreenRoute()
    data object More : ScreenRoute()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AzkariRoot()
        }
    }
}

@Composable
fun AzkariRoot(vm: AzkariViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val dark = state.settings.darkMode
    val context = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFF4CAF50),
            secondary = GoldAccent,
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            onBackground = Color(0xFFF1F5F9),
            onSurface = Color(0xFFF1F5F9)
        )
    } else {
        lightColorScheme(
            primary = EmeraldPrimary,
            secondary = GoldAccent,
            background = Color(0xFFF4F6F4),
            surface = Color.White,
            onBackground = Color(0xFF1A1C1A),
            onSurface = Color(0xFF1A1C1A)
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors) {
            var route by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home) }
            var showSettings by remember { mutableStateOf(false) }

            Scaffold(
                bottomBar = {
                    if (route !is ScreenRoute.Reader) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            NavigationBarItem(
                                selected = route is ScreenRoute.Home,
                                onClick = { route = ScreenRoute.Home },
                                icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                label = { Text("الرئيسية") }
                            )
                            NavigationBarItem(
                                selected = route is ScreenRoute.Tasbeeh,
                                onClick = { route = ScreenRoute.Tasbeeh },
                                icon = { Icon(Icons.Default.TouchApp, contentDescription = null) },
                                label = { Text("المسبحة") }
                            )
                            NavigationBarItem(
                                selected = route is ScreenRoute.Moods,
                                onClick = { route = ScreenRoute.Moods },
                                icon = { Icon(Icons.Default.Mood, contentDescription = null) },
                                label = { Text("شعورك") }
                            )
                            NavigationBarItem(
                                selected = route is ScreenRoute.More,
                                onClick = { route = ScreenRoute.More },
                                icon = { Icon(Icons.Default.GridView, contentDescription = null) },
                                label = { Text("المزيد") }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (val r = route) {
                        is ScreenRoute.Home -> HomeScreen(
                            state = state,
                            onOpenCategory = { route = ScreenRoute.Reader(it) },
                            onNavigate = { route = it },
                            onToggleDark = { vm.toggleDarkMode() },
                            onOpenSettings = { showSettings = true }
                        )
                        is ScreenRoute.Reader -> ZikrReaderScreen(
                            category = r.category,
                            settings = state.settings,
                            onBack = { route = ScreenRoute.Home },
                            onFontDelta = { vm.adjustFontSize(it) },
                            onCompleteOne = {
                                performTapHaptic(context, state.settings.vibrateOnTap)
                                vm.incrementTasbeeh(1)
                            },
                            onFinishCard = { vm.markZikrCompleted(r.category.id) }
                        )
                        is ScreenRoute.Tasbeeh -> TasbeehScreen(
                            state = state,
                            onTap = {
                                performTapHaptic(context, state.settings.vibrateOnTap)
                                vm.incrementTasbeeh(1)
                            }
                        )
                        is ScreenRoute.Moods -> MoodsScreen(
                            settings = state.settings,
                            onTapZikr = { performTapHaptic(context, state.settings.vibrateOnTap); vm.incrementTasbeeh(1) }
                        )
                        is ScreenRoute.AllahNames -> AllahNamesScreen(onBack = { route = ScreenRoute.More })
                        is ScreenRoute.CustomAzkar -> CustomAzkarScreen(
                            state = state,
                            onAdd = { t, txt, c, v -> vm.addCustomZikr(t, txt, c, v) },
                            onDelete = { vm.deleteCustomZikr(it) },
                            onBack = { route = ScreenRoute.More }
                        )
                        is ScreenRoute.HabitsStats -> HabitsStatsScreen(
                            state = state,
                            onToggleHabit = { vm.toggleHabit(it) },
                            onBack = { route = ScreenRoute.More }
                        )
                        is ScreenRoute.More -> MoreGridScreen(
                            onNavigate = { route = it },
                            onOpenCategory = { route = ScreenRoute.Reader(it) },
                            onOpenSettings = { showSettings = true },
                            onToggleDark = { vm.toggleDarkMode() }
                        )
                    }
                }
            }

            if (showSettings) {
                SettingsDialog(
                    current = state.settings,
                    onDismiss = { showSettings = false },
                    onSave = {
                        vm.updateSettings(it)
                        showSettings = false
                    }
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    state: AzkariUiState,
    onOpenCategory: (ZikrCategory) -> Unit,
    onNavigate: (ScreenRoute) -> Unit,
    onToggleDark: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hijriStr = remember { getHijriDateFormatted() }
    val gregStr = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)) }
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val dailyVerse = AzkarRepository.DAILY_VERSES[dayOfYear % AzkarRepository.DAILY_VERSES.size]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Emerald Green Top Banner matching screenshots
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldPrimary)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("أذكاري", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("$hijriStr • $gregStr", color = Color(0xFFC8E6C9), fontSize = 12.sp)
                    }
                    Row {
                        IconButton(onClick = onToggleDark) {
                            Icon(
                                if (state.settings.darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "الوضع الليلي",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Bismillah Header
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.settings.darkMode) Color(0xFF81C784) else EmeraldPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
            }
        }

        // Circular Story-style Athkar Shortcuts
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(AzkarRepository.CATEGORIES) { cat ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onOpenCategory(cat) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, EmeraldLight, CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                cat.shortTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.settings.darkMode) Color(0xFF81C784) else EmeraldPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(cat.shortTitle, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        // 4 Quick Tool Tiles (matching screenshot 2)
        item {
            Text(
                "الاختصارات",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile("المسبحة", Icons.Default.TouchApp, Modifier.weight(1f)) {
                    onNavigate(ScreenRoute.Tasbeeh)
                }
                QuickTile("بماذا تشعر؟", Icons.Default.Mood, Modifier.weight(1f)) {
                    onNavigate(ScreenRoute.Moods)
                }
                QuickTile("أذكاري", Icons.Default.EditNote, Modifier.weight(1f)) {
                    onNavigate(ScreenRoute.CustomAzkar)
                }
                QuickTile("الأسماء الحسنى", Icons.Default.AutoAwesome, Modifier.weight(1f)) {
                    onNavigate(ScreenRoute.AllahNames)
                }
            }
        }

        // Daily Stats Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable {
                    onNavigate(ScreenRoute.HabitsStats)
                },
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("إنجازك اليوم", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "تسبيح اليوم: ${state.todayStat.tasbeehCount} • أذكار مكتملة: ${state.todayStat.azkarCompletedCount}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = EmeraldLight)
                }
            }
        }

        // Verse of the Day Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.settings.darkMode) Color(0xFF1B3320) else Color(0xFFE8F5E9)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("آية اليوم", fontWeight = FontWeight.Bold, color = EmeraldLight, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        dailyVerse,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        lineHeight = 30.sp
                    )
                }
            }
        }

        // Category List Cards
        item {
            Text(
                "أذكار المسلم",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        items(AzkarRepository.CATEGORIES) { cat ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onOpenCategory(cat) },
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(cat.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("${cat.items.size} ذكر", fontSize = 12.sp, color = Color.Gray)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldPrimary)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("اقرأ", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun QuickTile(title: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(EmeraldPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZikrReaderScreen(
    category: ZikrCategory,
    settings: AzkariSettings,
    onBack: () -> Unit,
    onFontDelta: (Int) -> Unit,
    onCompleteOne: () -> Unit,
    onFinishCard: () -> Unit
) {
    val remainingMap = remember(category.id) {
        mutableStateMapOf<String, Int>().apply {
            category.items.forEach { put(it.id, it.count) }
        }
    }
    val completedCount = remainingMap.values.count { it == 0 }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Column {
                        Text(category.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("$completedCount / ${category.items.size} مكتمل", fontSize = 12.sp, color = Color(0xFFC8E6C9))
                    }
                },
                actions = {
                    IconButton(onClick = { onFontDelta(-2) }) { Text("أ-", color = Color.White, fontWeight = FontWeight.Bold) }
                    IconButton(onClick = { onFontDelta(+2) }) { Text("أ+", color = Color.White, fontWeight = FontWeight.Bold) }
                    IconButton(onClick = {
                        category.items.forEach { remainingMap[it.id] = it.count }
                    }) { Icon(Icons.Default.Refresh, contentDescription = "إعادة") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(category.items, key = { it.id }) { item ->
                val rem = remainingMap[item.id] ?: item.count
                ZikrCardItem(
                    item = item,
                    remaining = rem,
                    fontSizeSp = settings.fontSizeSp,
                    onTap = {
                        if (rem > 0) {
                            val next = rem - 1
                            remainingMap[item.id] = next
                            onCompleteOne()
                            if (next == 0) onFinishCard()
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ZikrCardItem(
    item: ZikrItem,
    remaining: Int,
    fontSizeSp: Int,
    onTap: () -> Unit
) {
    val isDone = remaining == 0
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onTap() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDone) 0.dp else 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.bismillahOrIntro.isNotBlank()) {
                    Text(
                        item.bismillahOrIntro,
                        fontSize = (fontSizeSp - 3).sp,
                        color = EmeraldLight,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    item.text,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.65f).sp,
                    textAlign = TextAlign.Center,
                    color = if (isDone) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.onSurface
                )
                if (item.virtue.isNotBlank()) {
                    Text(
                        item.virtue,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                }
            }
            // Full-width bottom counter bar (matches screenshots 3 & 10)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDone) Color(0xFF991B1B) else EmeraldPrimary)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isDone) "تم ✓" else "$remaining",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun TasbeehScreen(
    state: AzkariUiState,
    onTap: () -> Unit
) {
    val presets = listOf(
        "سُبْحَانَ اللَّهِ",
        "الْحَمْدُ لِلَّهِ",
        "لَا إِلَٰهَ إِلَّا اللَّهُ",
        "اللَّهُ أَكْبَرُ",
        "أَسْتَغْفِرُ اللَّهَ",
        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"
    )
    var selectedPhrase by remember { mutableStateOf(presets[0]) }
    var target by remember { mutableIntStateOf(33) } // 33, 100, or 0 for infinite
    var sessionCount by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("المسبحة الإلكترونية", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = EmeraldLight)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { phrase ->
                    FilterChip(
                        selected = selectedPhrase == phrase,
                        onClick = { selectedPhrase = phrase; sessionCount = 0 },
                        label = { Text(phrase, fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(33 to "33", 100 to "100", 0 to "مفتوح ∞").forEach { (t, lbl) ->
                    FilterChip(
                        selected = target == t,
                        onClick = { target = t },
                        label = { Text(lbl) }
                    )
                }
            }
        }

        // Big Tactile Counter Circle
        Box(
            modifier = Modifier
                .size(230.dp)
                .clip(CircleShape)
                .background(EmeraldPrimary)
                .clickable {
                    sessionCount = if (target > 0 && sessionCount >= target) 1 else sessionCount + 1
                    onTap()
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                Text(selectedPhrase, color = Color(0xFFC8E6C9), fontSize = 16.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "$sessionCount",
                    color = Color.White,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold
                )
                if (target > 0) {
                    Text("من $target", color = Color(0xFFA5D6A7), fontSize = 14.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("مجموع اليوم: ${state.todayStat.tasbeehCount} | الكلي: ${state.totalTasbeehAllTime}", fontSize = 13.sp)
            OutlinedButton(onClick = { sessionCount = 0 }) {
                Text("تصفير")
            }
        }
    }
}

@Composable
fun MoodsScreen(
    settings: AzkariSettings,
    onTapZikr: () -> Unit
) {
    var selectedMood by remember { mutableStateOf(AzkarRepository.MOODS.first()) }
    val remainingMap = remember(selectedMood.id) {
        mutableStateMapOf<String, Int>().apply {
            selectedMood.items.forEach { put(it.id, it.count) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("بماذا تشعر؟", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = EmeraldLight)
            Text("اختر شعورك ليظهر لك الذكر والدعاء المناسب", fontSize = 13.sp, color = Color.Gray)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AzkarRepository.MOODS) { mood ->
                    FilterChip(
                        selected = selectedMood.id == mood.id,
                        onClick = { selectedMood = mood },
                        label = { Text("${mood.emoji} ${mood.label}") }
                    )
                }
            }
        }
        items(selectedMood.items, key = { it.id }) { item ->
            val rem = remainingMap[item.id] ?: item.count
            ZikrCardItem(
                item = item,
                remaining = rem,
                fontSizeSp = settings.fontSizeSp,
                onTap = {
                    if (rem > 0) {
                        remainingMap[item.id] = rem - 1
                        onTapZikr()
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllahNamesScreen(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) AzkarRepository.ALLAH_NAMES
        else AzkarRepository.ALLAH_NAMES.filter {
            it.name.contains(query) || it.meaning.contains(query)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                },
                title = { Text("أسماء الله الحسنى (99)") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(14.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث في الأسماء أو المعاني...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(EmeraldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${item.number}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EmeraldLight)
                                Text(item.meaning, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAzkarScreen(
    state: AzkariUiState,
    onAdd: (String, String, Int, String) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    val remainingMap = remember { mutableStateMapOf<Long, Int>() }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                },
                title = { Text("أذكاري الخاصة") }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = EmeraldPrimary, contentColor = Color.White) {
                Icon(Icons.Default.Add, contentDescription = "إضافة ذكر")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize().padding(14.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.customAzkar.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "أضف أذكارك أو أدعيتك الخاصة بالضغط على زر (+) بالأسفل.",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.customAzkar, key = { it.id }) { item ->
                    val rem = remainingMap[item.id] ?: item.targetCount
                    Card(modifier = Modifier.fillMaxWidth().clickable {
                        if (rem > 0) remainingMap[item.id] = rem - 1 else remainingMap[item.id] = item.targetCount
                    }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, fontWeight = FontWeight.Bold, color = EmeraldLight)
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف")
                                }
                            }
                            Text(item.text, fontSize = state.settings.fontSizeSp.sp, lineHeight = (state.settings.fontSizeSp * 1.5f).sp)
                            if (item.virtue.isNotBlank()) Text(item.virtue, fontSize = 12.sp, color = Color.Gray)
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                    .background(if (rem == 0) Color(0xFF991B1B) else EmeraldPrimary)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (rem == 0) "تم ✓ (اضغط للإعادة)" else "$rem", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var text by remember { mutableStateOf("") }
        var count by remember { mutableStateOf("3") }
        var virtue by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة ذكر أو دعاء خاص") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("العنوان") })
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("نص الذكر أو الدعاء") }, minLines = 3)
                    OutlinedTextField(
                        value = count,
                        onValueChange = { count = it },
                        label = { Text("عدد التكرار") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(value = virtue, onValueChange = { virtue = it }, label = { Text("ملاحظة / فضل (اختياري)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) {
                        onAdd(title, text, count.toIntOrNull() ?: 1, virtue)
                        showAdd = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsStatsScreen(
    state: AzkariUiState,
    onToggleHabit: (String) -> Unit,
    onBack: () -> Unit
) {
    val today = state.todayStat
    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                title = { Text("متعقب العادات والإحصائيات") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("إجمالي تسبيحاتك", color = Color(0xFFC8E6C9))
                        Text("${state.totalTasbeehAllTime}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text("اليوم: ${today.tasbeehCount} تسبيحة • ${today.azkarCompletedCount} ذكر مكتمل", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
            item { Text("وردك اليومي", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            val habits = listOf(
                Triple("morning", "أذكار الصباح", today.morningDone),
                Triple("evening", "أذكار المساء", today.eveningDone),
                Triple("sleep", "أذكار النوم", today.sleepDone),
                Triple("quran", "الورد القرآني اليومي", today.quranDone),
                Triple("witr", "صلاة الوتر", today.witrDone)
            )
            items(habits) { (key, label, done) ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onToggleHabit(key) }) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Checkbox(checked = done, onCheckedChange = { onToggleHabit(key) })
                    }
                }
            }
        }
    }
}

@Composable
fun MoreGridScreen(
    onNavigate: (ScreenRoute) -> Unit,
    onOpenCategory: (ZikrCategory) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDark: () -> Unit
) {
    data class GridTool(val title: String, val icon: ImageVector, val action: () -> Unit)
    val tools = listOf(
        GridTool("أذكار الصباح", Icons.Default.WbSunny) { onOpenCategory(AzkarRepository.CATEGORIES[0]) },
        GridTool("أذكار المساء", Icons.Default.NightsStay) { onOpenCategory(AzkarRepository.CATEGORIES[1]) },
        GridTool("المسبحة", Icons.Default.TouchApp) { onNavigate(ScreenRoute.Tasbeeh) },
        GridTool("بماذا تشعر؟", Icons.Default.Mood) { onNavigate(ScreenRoute.Moods) },
        GridTool("أسماء الله الحسنى", Icons.Default.AutoAwesome) { onNavigate(ScreenRoute.AllahNames) },
        GridTool("أذكاري الخاصة", Icons.Default.EditNote) { onNavigate(ScreenRoute.CustomAzkar) },
        GridTool("الرقية الشرعية", Icons.Default.Shield) { onOpenCategory(AzkarRepository.CATEGORIES[5]) },
        GridTool("متعقب العادات", Icons.Default.CheckCircle) { onNavigate(ScreenRoute.HabitsStats) },
        GridTool("أدعية مختارة", Icons.Default.Favorite) { onOpenCategory(AzkarRepository.CATEGORIES[6]) },
        GridTool("الوضع الليلي", Icons.Default.DarkMode) { onToggleDark() },
        GridTool("التذكير والإعدادات", Icons.Default.Settings) { onOpenSettings() }
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().background(EmeraldPrimary).padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("المزيد", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(tools) { t ->
                QuickTile(t.title, t.icon, Modifier.fillMaxWidth(), t.action)
            }
        }
    }
}

@Composable
fun SettingsDialog(
    current: AzkariSettings,
    onDismiss: () -> Unit,
    onSave: (AzkariSettings) -> Unit
) {
    var dark by remember { mutableStateOf(current.darkMode) }
    var vib by remember { mutableStateOf(current.vibrateOnTap) }
    var morning by remember { mutableStateOf(current.morningReminderEnabled) }
    var evening by remember { mutableStateOf(current.eveningReminderEnabled) }
    var sleep by remember { mutableStateOf(current.sleepReminderEnabled) }
    var periodic by remember { mutableIntStateOf(current.periodicIstighfarHours) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الإعدادات والتذكير") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingSwitchRow("الوضع الليلي", dark) { dark = it }
                SettingSwitchRow("اهتزاز مع العدّاد", vib) { vib = it }
                HorizontalDivider()
                SettingSwitchRow("تذكير أذكار الصباح (7:00 ص)", morning) { morning = it }
                SettingSwitchRow("تذكير أذكار المساء (5:00 م)", evening) { evening = it }
                SettingSwitchRow("تذكير أذكار النوم (10:30 م)", sleep) { sleep = it }
                Text("تذكير دوري بالاستغفار:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "إيقاف", 1 to "كل ساعة", 2 to "كل ساعتين", 3 to "3 ساعات").forEach { (h, lbl) ->
                        FilterChip(selected = periodic == h, onClick = { periodic = h }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    current.copy(
                        darkMode = dark,
                        vibrateOnTap = vib,
                        morningReminderEnabled = morning,
                        eveningReminderEnabled = evening,
                        sleepReminderEnabled = sleep,
                        periodicIstighfarHours = periodic
                    )
                )
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun getHijriDateFormatted(): String {
    return try {
        val hijri = HijrahDate.now()
        val fmt = DateTimeFormatter.ofPattern("dd / MM / yyyy هـ", Locale("ar"))
        hijri.format(fmt)
    } catch (_: Exception) {
        ""
    }
}

private fun performTapHaptic(context: Context, enabled: Boolean) {
    if (!enabled) return
    try {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vib.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
    } catch (_: Exception) {
    }
}
