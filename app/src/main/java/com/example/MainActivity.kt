package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.*
import com.example.ui.GameViewModel
import com.example.ui.TranslationLexicon
import com.example.ui.theme.*
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup edge-to-edge transparent drawing bars
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            MyApplicationTheme {
                val viewModel: GameViewModel = viewModel()
                GameAppContent(viewModel)
            }
        }
    }
}

@Composable
fun GameAppContent(viewModel: GameViewModel) {
    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val activeTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val lang = state.currentLanguage

    fun trans(key: String): String = TranslationLexicon.translate(key, lang)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // High fidelity bottom bar adhering to Safe Areas
            NavigationBar(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = SlateDark,
                tonalElevation = 8.dp
            ) {
                listOf(
                    Triple("dashboard", Icons.Filled.Home, "tab_dashboard"),
                    Triple("workshop", Icons.Filled.Build, "tab_workshop"),
                    Triple("shop", Icons.Filled.ShoppingCart, "tab_shop"),
                    Triple("os_creator", Icons.Filled.Edit, "tab_os"),
                    Triple("hr_marketing", Icons.Filled.AccountBox, "tab_hr_marketing"),
                    Triple("metrics", Icons.Filled.Info, "tab_metrics"),
                    Triple("leaderboard", Icons.Filled.Star, "tab_leaderboard")
                ).forEach { (tabId, icon, labelKey) ->
                    val selected = activeTab == tabId
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.setTab(tabId) },
                        icon = { Icon(icon, contentDescription = trans(labelKey)) },
                        label = { Text(trans(labelKey), fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberCyan,
                            selectedTextColor = CyberCyan,
                            indicatorColor = CardDark,
                            unselectedTextColor = SoftGreyText,
                            unselectedIconColor = SoftGreyText
                        ),
                        modifier = Modifier.testTag("nav_item_$tabId")
                    )
                }
            }
        },
        containerColor = SpaceBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SpaceBlack)
        ) {
            // Enterprise Hub Stats Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateDark)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Game Day & Header Stats
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${trans("day")} ${state.shopDay}",
                            color = PureWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberCyan.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Lvl ${state.levelHex}",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = state.companyName,
                        color = SoftGreyText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Balance, Rating, Logistics Hub
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$${String.format("%,d", state.cash)}",
                            color = BioGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${String.format("%.1f", state.customerRating)} ★",
                                color = SoftGreyText,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${String.format("%.1f", state.userMarketShare)}% ${trans("market_share")}",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    // Controls Module (Translation Toggle + Next Day)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Button(
                            onClick = { viewModel.triggerNextDay() },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("btn_next_day")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(trans("next_day"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (lang == "RU") "EN" else "RU",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.setLanguage(if (lang == "RU") "EN" else "RU") }
                        )
                    }
                }
            }

            // News Ticker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardDark)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(DangerRed)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = trans("news_flash"),
                        color = PureWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = state.currentNewsHeadline,
                    color = BrightGold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = BoundaryGrey, thickness = 1.dp)

            // Dynamic view loading based on tabs
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    "dashboard" -> DashboardScreen(state, viewModel) { trans(it) }
                    "workshop" -> WorkshopScreen(state, viewModel) { trans(it) }
                    "shop" -> ShopScreen(state, viewModel) { trans(it) }
                    "os_creator" -> OSCreatorScreen(state, viewModel) { trans(it) }
                    "hr_marketing" -> HRMarketingScreen(state, viewModel) { trans(it) }
                    "metrics" -> MetricsScreen(state, viewModel) { trans(it) }
                    "leaderboard" -> LeaderboardScreen(state, viewModel) { trans(it) }
                }
            }
        }
    }
}

// --- TAB SCREENS ---

@Composable
fun DashboardScreen(state: GameState, viewModel: GameViewModel, trans: (String) -> String) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf(state.companyName) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome and Company Profile Node
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = trans("welcome"),
                            fontSize = 18.sp,
                            color = CyberCyan,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = trans("rename_prompt"), tint = SoftGreyText)
                        }
                    }
                    Text(
                        text = "${trans("company_name")}: ${state.companyName}",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.currentNewsDetail,
                        color = SoftGreyText,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Manufacturer Direct Contracts Panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        trans("active_contracts"),
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.activeContracts.isEmpty()) {
                        Text(
                            trans("no_contracts"),
                            color = SoftGreyText,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    } else {
                        state.activeContracts.forEach { contract ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(CardDark, shape = RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${contract.brandName} Silicon", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Row {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(BioGreen.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("-${contract.discountPercent}%", color = BioGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${contract.activeDaysRemaining}d left", color = SoftGreyText, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Progress Graph (Procedural Canvas Drawing)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        trans("stats_growth"),
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Simple Stats Dashboard Grid Row
                    listOf(
                        trans("stat_total_rev") to "$${String.format("%,d", state.globalStatistics.totalRevenueEarned)}",
                        trans("stat_assembled") to "${state.globalStatistics.totalDevicesAssembled}",
                        trans("stat_sold") to "${state.globalStatistics.totalDevicesSold}",
                        trans("stat_completed") to "${state.globalStatistics.totalOrdersCompleted}",
                        trans("stat_bugs") to "${state.globalStatistics.totalBugsSmashed}",
                        trans("stat_os_appeal") to "${state.globalStatistics.osSensationRating} Hype",
                        trans("stat_max_temp") to "${state.globalStatistics.maximumStressTempReached}°C"
                    ).forEach { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, color = SoftGreyText, fontSize = 13.sp)
                            Text(value, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(trans("rename_prompt"), color = PureWhite) },
            text = {
                OutlinedTextField(
                    value = inputName,
                    onValueChange = { inputName = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = BoundaryGrey,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setCompanyName(inputName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan)
                ) {
                    Text("OK", color = SpaceBlack)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = SoftGreyText)
                }
            },
            containerColor = CardDark
        )
    }
}

@Composable
fun ShopScreen(state: GameState, viewModel: GameViewModel, trans: (String) -> String) {
    var filterType by remember { mutableStateOf<ComponentType?>(null) }
    val catalog = viewModel.getShopCatalogWithDayPrice()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            trans("store_title"),
            fontSize = 18.sp,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
        Text(
            trans("store_desc"),
            color = SoftGreyText,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Parts Categories Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (filterType == null) CyberCyan else SlateDark)
                    .clickable { filterType = null }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Все (All)", color = if (filterType == null) SpaceBlack else PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            ComponentType.values().forEach { type ->
                val selected = filterType == type
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) CyberCyan else SlateDark)
                        .clickable { filterType = type }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(type.name, color = if (selected) SpaceBlack else PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Shop items and Inventory Grid layout
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Components List
            val filteredCatalog = if (filterType == null) catalog else catalog.filter { it.type == filterType }
            
            items(filteredCatalog) { part ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDark),
                    border = BorderStroke(1.dp, if (part.tier == ComponentTier.ULTRA) BrightGold else BoundaryGrey)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(part.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when (part.tier) {
                                                ComponentTier.ENTRY -> Color.Gray
                                                ComponentTier.MID -> CyberCyan.copy(alpha = 0.2f)
                                                ComponentTier.HIGH -> ElectricPurple.copy(alpha = 0.2f)
                                                ComponentTier.ULTRA -> BrightGold.copy(alpha = 0.2f)
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = part.tier.name,
                                        color = when (part.tier) {
                                            ComponentTier.ENTRY -> Color.White
                                            ComponentTier.MID -> CyberCyan
                                            ComponentTier.HIGH -> ElectricPurple
                                            ComponentTier.ULTRA -> BrightGold
                                        },
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text("${part.brand} | Slot: ${part.slotCompatibility}", color = SoftGreyText, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Perf: ${part.performance} | Heat: ${part.heatGenCelsius}°C | Power: ${part.powerDrawWatts}W",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(part.description, color = SoftGreyText, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 2)
                        }
                        
                        // Buy panel
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$${part.cost}",
                                color = BioGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            if (part.cost < part.originalPrice) {
                                Text(
                                    text = "MSRP $${part.originalPrice}",
                                    color = SoftGreyText,
                                    fontSize = 10.sp,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { viewModel.purchaseComponent(part) },
                                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                                enabled = state.cash >= part.cost,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("buy_part_${part.id}")
                            ) {
                                Text(trans("buy_action"), fontSize = 11.sp, color = SpaceBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Inventory section header
            item {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = BoundaryGrey)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    trans("inventory_title"),
                    fontSize = 16.sp,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.inventory.isEmpty()) {
                item {
                    Text(
                        trans("empty_inv"),
                        color = SoftGreyText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                }
            } else {
                items(state.inventory) { invPart ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(1.dp, BoundaryGrey)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(invPart.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${invPart.type.name} / Perf: ${invPart.performance}", color = SoftGreyText, fontSize = 11.sp)
                            }
                            Button(
                                onClick = { viewModel.sellComponent(invPart) },
                                colors = ButtonDefaults.buttonColors(containerColor = RetroOrange),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text("${trans("sell_action")} $${(invPart.cost * 0.65).toInt()}", fontSize = 10.sp, color = PureWhite)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkshopScreen(state: GameState, viewModel: GameViewModel, trans: (String) -> String) {
    val currentDevice = state.currentDeviceInAssembly
    val focusSlot by viewModel.assemblyFocusSlot.collectAsStateWithLifecycle()
    val testRunning by viewModel.isStressTesting.collectAsStateWithLifecycle()
    val liveTemp by viewModel.stressTemp.collectAsStateWithLifecycle()
    val liveDraw by viewModel.stressDraw.collectAsStateWithLifecycle()
    val livePerf by viewModel.stressPerf.collectAsStateWithLifecycle()
    val testStatus by viewModel.stressStatus.collectAsStateWithLifecycle()

    var deviceModelName by remember { mutableStateOf("") }

    if (currentDevice == null) {
        // Initial setup for choosing components
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    trans("workshop_title"),
                    fontSize = 18.sp,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    trans("no_active_build"),
                    color = SoftGreyText,
                    fontSize = 12.sp
                )
            }

            // Types setup card triggers
            item {
                OutlinedTextField(
                    value = deviceModelName,
                    onValueChange = { deviceModelName = it },
                    label = { Text(trans("device_name_field")) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedLabelColor = CyberCyan,
                        unfocusedLabelColor = SoftGreyText,
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = BoundaryGrey
                    )
                )
            }

            items(DeviceType.values()) { type ->
                val themeColor = when (type) {
                    DeviceType.PC -> CyberCyan
                    DeviceType.PHONE -> BioGreen
                    DeviceType.LAPTOP -> ElectricPurple
                    DeviceType.CONSOLE -> NeonPink
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.startNewAssembly(type, deviceModelName) },
                    colors = CardDefaults.cardColors(containerColor = SlateDark),
                    border = BorderStroke(1.dp, themeColor)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(themeColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (type) {
                                    DeviceType.PC -> Icons.Filled.Build
                                    DeviceType.PHONE -> Icons.Filled.ShoppingCart
                                    DeviceType.LAPTOP -> Icons.Filled.Edit
                                    DeviceType.CONSOLE -> Icons.Filled.Star
                                },
                                contentDescription = null,
                                tint = themeColor
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = when (type) {
                                    DeviceType.PC -> trans("create_pc")
                                    DeviceType.PHONE -> trans("create_phone")
                                    DeviceType.LAPTOP -> trans("create_laptop")
                                    DeviceType.CONSOLE -> trans("create_console")
                                },
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                "Создать превосходный ${type.displayName} в мастерской",
                                color = SoftGreyText,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Customer Active Request Tickets
            item {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BoundaryGrey)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(trans("client_orders"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardDark)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("${state.activeOrders.size}/4", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (state.activeOrders.isEmpty()) {
                item {
                    Text(
                        "Заказы отсутствуют. Клиенты появятся завтра после смены суток.",
                        color = SoftGreyText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(state.activeOrders) { order ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SlateDark),
                        border = BorderStroke(1.dp, BoundaryGrey)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${order.customerName} (${order.deviceType.displayName})", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(BioGreen.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("+$${order.paymentCash}", color = BioGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${trans("order_issue")}: ${order.issueDescription}", color = SoftGreyText, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${trans("required_perf")}: ${order.requiredMinPerformance}", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.acceptOrder(order) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                            ) {
                                Text(trans("accept_order_action"), color = SpaceBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Device under construction view
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(currentDevice.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(currentDevice.type.displayName, color = SoftGreyText, fontSize = 12.sp)
                }
                Button(
                    onClick = { viewModel.cancelActiveAssembly() },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(trans("scrap_build"), fontSize = 10.sp, color = PureWhite)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Spec Board Layout
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(trans("current_device_specs"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SpecIndicator(trans("performance"), "${currentDevice.totalPerformance}", CyberCyan)
                        SpecIndicator(trans("power"), "${currentDevice.totalPowerWattage}W", BrightGold)
                        SpecIndicator(trans("heat"), "${currentDevice.totalHeatCelsius}°C", RetroOrange)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BluePrint Socket visual rendering panel (Slot mapping)
            Text("Конфигуратор сокетов (Socket Board)", color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            
            // Draw visual Socket pins structure
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, CyberCyan)
                    .drawBehind {
                        // High quality procedurally generated blueprint PCB background lines
                        val brush = Brush.linearGradient(listOf(SlateDark, SpaceBlack))
                        drawRect(brush)
                        val boardGridStroke = 1.0f
                        for (i in 0..size.width.toInt() step 40) {
                            drawLine(Color(0xFF14243A), Offset(i.toFloat(), 0f), Offset(i.toFloat(), size.height), boardGridStroke)
                        }
                        for (j in 0..size.height.toInt() step 40) {
                            drawLine(Color(0xFF14243A), Offset(0f, j.toFloat()), Offset(size.width, j.toFloat()), boardGridStroke)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Sockets grids
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val activeKeys = currentDevice.slots.keys.toList()
                    val chunked = activeKeys.chunked(4)
                    chunked.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowKeys.forEach { key ->
                                val installedPart = currentDevice.slots[key]
                                Box(
                                    modifier = Modifier
                                        .size(45.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (installedPart != null) CyberCyan.copy(alpha = 0.35f) else CardDark)
                                        .border(1.dp, if (installedPart != null) CyberCyan else BoundaryGrey, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.selectAssemblySlot(key) }
                                        .testTag("socket_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(key, fontSize = 8.sp, color = SoftGreyText, fontWeight = FontWeight.Bold)
                                        Icon(
                                            imageVector = if (installedPart != null) Icons.Filled.CheckCircle else Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = if (installedPart != null) BioGreen else SoftGreyText,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sub-select panel when focusing on a slot! Show compatible parts in warehouse inventory.
            if (focusSlot != null) {
                val activeFocus = focusSlot!!
                Text("Выбор компонента для $activeFocus", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))

                // Map compatibility filter based on slot type keys
                val compatibleInventory = state.inventory.filter { part ->
                    when (activeFocus) {
                        "CASE", "CONSOLE_SHELL", "LAPTOP_CHASSIS" -> part.type == ComponentType.CASE || part.type == ComponentType.CONSOLE_SHELL || part.type == ComponentType.LAPTOP_CHASSIS
                        "CPU", "SOC", "MOBILE_CPU", "CONSOLE_SOC" -> part.type == ComponentType.CPU || part.type == ComponentType.SOC || part.type == ComponentType.MOBILE_CPU || part.type == ComponentType.CONSOLE_SOC
                        "GPU", "MOBILE_GPU" -> part.type == ComponentType.GPU || part.type == ComponentType.MOBILE_GPU
                        "COOLING", "THERMAL_UNIT" -> part.type == ComponentType.COOLING || part.type == ComponentType.THERMAL_UNIT
                        "MOTHERBOARD", "UNIFIED_BOARD" -> part.type == ComponentType.MOTHERBOARD || part.type == ComponentType.UNIFIED_BOARD
                        "RAM" -> part.type == ComponentType.RAM
                        "STORAGE" -> part.type == ComponentType.STORAGE
                        "BATTERY" -> part.type == ComponentType.BATTERY
                        "SCREEN" -> part.type == ComponentType.SCREEN
                        "CAMERA" -> part.type == ComponentType.CAMERA
                        else -> false
                    }
                }

                if (compatibleInventory.isEmpty()) {
                    Text("В Вашем инвентаре нет совместимых компонентов. Приобретите их в магазине.", color = RetroOrange, fontSize = 12.sp)
                } else {
                    compatibleInventory.forEach { part ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { viewModel.installComponentToAssembly(part) }
                        ) {
                            Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(part.name, color = PureWhite, fontSize = 12.sp)
                                Text("Perf: ${part.performance}", color = CyberCyan, fontSize = 11.sp)
                            }
                        }
                    }
                }
                TextButton(onClick = { viewModel.selectAssemblySlot(null) }) {
                    Text("Закрыть выбор", color = DangerRed)
                }
            }

            // Assembly Manual steps checks checklist buttons
            Spacer(modifier = Modifier.height(16.dp))
            Text(trans("post_assembly_checks"), color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.applyThermalPaste() },
                    colors = ButtonDefaults.buttonColors(containerColor = if (currentDevice.pasteApplied) BioGreen else CardDark),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Text(if (currentDevice.pasteApplied) "Подмазано (Paste OK)" else trans("thermal_paste_action"), fontSize = 10.sp)
                }
                Button(
                    onClick = { viewModel.secureScrews() },
                    colors = ButtonDefaults.buttonColors(containerColor = if (currentDevice.screwsSecured) BioGreen else CardDark),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Text(if (currentDevice.screwsSecured) "Завинчено (Screws OK)" else trans("screws_action"), fontSize = 10.sp)
                }
            }

            // OS Install selection
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(trans("os_installer_label"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val allOSOptions = listOf("FreeDOS", "Windowz 12", "RobotOS", "FruitOS") + state.customOSList.map { it.name }
                    var osExpanded by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SlateDark, RoundedCornerShape(8.dp))
                            .clickable { osExpanded = !osExpanded }
                            .padding(12.dp)
                    ) {
                        Text(currentDevice.installedOSName, color = CyberCyan, fontWeight = FontWeight.Bold)
                    }

                    if (osExpanded) {
                        Column {
                            allOSOptions.forEach { osOpt ->
                                Text(
                                    text = osOpt,
                                    color = PureWhite,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.installOSOnAssembly(osOpt)
                                            osExpanded = false
                                        }
                                        .padding(10.dp)
                                        .background(SlateDark)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live Diagnostics Benchmark Engine Render
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(trans("stress_test_dashboard"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (testRunning) {
                        // Procedural Canvas displaying animated Stress Signal charts
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .background(SlateDark, shape = RoundedCornerShape(8.dp))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(Color(0xFFCCCCCC), Offset(0f, size.height/2), Offset(size.width, size.height/2), 1f)
                                
                                val path = Path()
                                path.moveTo(0f, size.height / 2)
                                for (x in 0..size.width.toInt() step 5) {
                                    val yFraction = sin((x.toFloat() / 20.0) + (System.currentTimeMillis() / 150.0)) * 25.0
                                    path.lineTo(x.toFloat(), (size.height / 2) + yFraction.toFloat())
                                }
                                drawPath(path, CyberCyan, style = Stroke(2f))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${trans("stress_draw_watts")}: $liveDraw W", color = SoftGreyText, fontSize = 11.sp)
                            Text("${trans("stress_temp")}: $liveTemp °C", color = if (liveTemp > 85) RetroOrange else CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${trans("performance")}: $livePerf Score", color = BioGreen, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { viewModel.startStressTest() },
                            colors = ButtonDefaults.buttonColors(containerColor = RetroOrange),
                            enabled = !testRunning,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(trans("stress_test_btn"), fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardDark)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "STATUS: $testStatus",
                            color = when (testStatus) {
                                "SUCCESS" -> BioGreen
                                "RUNNING" -> CyberCyan
                                "THERMAL_THROTTLE" -> BrightGold
                                "BSOD_MELTDOWN", "BSOD_SHORT_CIRCUIT_PSU" -> DangerRed
                                else -> SoftGreyText
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Completion options direct sell vs delivery
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { viewModel.completeDeviceAssembly() },
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                enabled = !currentDevice.isAssembled,
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Text(trans("complete_assembly_btn"), color = SpaceBlack, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (currentDevice.isAssembled) {
                // If the device is finished and verified, they can sell or submit to clients
                Text("Реализация готового продукта (Production Dispatch)", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))

                // Sell open market
                Button(
                    onClick = { viewModel.sellDeviceToPublic() },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    modifier = Modifier.fillMaxWidth().height(36.dp)
                ) {
                    Text(trans("sell_device_public"), color = SpaceBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Check active tickets that can receive this device!
                state.activeOrders.forEach { order ->
                    val compatibleDevice = currentDevice.type == order.deviceType
                    val performanceMatch = currentDevice.totalPerformance >= order.requiredMinPerformance
                    val osRequirementsMet = if (order.minOSRequired != null) currentDevice.installedOSName == order.minOSRequired else true

                    if (compatibleDevice && performanceMatch && osRequirementsMet) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { viewModel.submitCompletedOrder(order.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        ) {
                            Text("${trans("submit_order_action")} (${order.customerName})", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OSCreatorScreen(state: GameState, viewModel: GameViewModel, trans: (String) -> String) {
    val currentODraft by viewModel.osCreationInProgress.collectAsStateWithLifecycle()
    val bugScore by viewModel.bugSmasherScore.collectAsStateWithLifecycle()

    var osInputName by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf(DeviceType.PC) }
    var selectedKernel by remember { mutableStateOf(KernelType.HYBRID) }
    var accentSelectionHex by remember { mutableStateOf("#00D2FF") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                trans("os_title"),
                fontSize = 18.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                trans("os_desc"),
                color = SoftGreyText,
                fontSize = 12.sp
            )
        }

        if (currentODraft == null) {
            // Setup Draft Parameters Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDark),
                    border = BorderStroke(1.dp, BoundaryGrey)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(trans("design_new_os"), color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = osInputName,
                            onValueChange = { osInputName = it },
                            label = { Text(trans("os_name_placeholder")) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = BoundaryGrey
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(trans("target_platform"), color = SoftGreyText, fontSize = 12.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            DeviceType.values().forEach { d ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { selectedPlatform = d }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    RadioButton(selected = selectedPlatform == d, onClick = { selectedPlatform = d })
                                    Text(d.displayName, color = PureWhite, fontSize = 11.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(trans("kernel_type"), color = SoftGreyText, fontSize = 12.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            KernelType.values().forEach { k ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { selectedKernel = k }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    RadioButton(selected = selectedKernel == k, onClick = { selectedKernel = k })
                                    Text(k.name, color = PureWhite, fontSize = 11.sp)
                                }
                            }
                        }

                        // Colors Palette selection
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(trans("theme"), color = SoftGreyText, fontSize = 12.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf("#00D2FF", "#00FF7F", "#8A2BE2", "#FF1493", "#FFFFD7").forEach { colorHex ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(colorHex)))
                                        .border(2.dp, if (accentSelectionHex == colorHex) PureWhite else Color.Transparent, CircleShape)
                                        .clickable { accentSelectionHex = colorHex }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.initNewOSDesign(osInputName, selectedKernel, selectedPlatform, accentSelectionHex) },
                            colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Инициализировать код ОС (Init Code)", color = SpaceBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Lab Compiler Debug screen
            val draft = currentODraft!!
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDark),
                    border = BorderStroke(1.dp, Color(android.graphics.Color.parseColor(draft.themeColorHex)))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Офис разработки: ${draft.name}", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Kernel: ${draft.kernelType.name} | Target: ${draft.targetPlatform.displayName}", color = SoftGreyText, fontSize = 12.sp)

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(trans("os_modules"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(trans("module_desc"), color = SoftGreyText, fontSize = 10.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        // Features integration toggle check box list
                        listOf(
                            "Многозадачность (Multitasking)",
                            "Облачная синхронизация (Cloud Sync)",
                            "Песочница безопасности (Secure Sandbox)",
                            "Эмулятор среды (Virtual Machine APPs)",
                            "Интеграция ИИ чипов (Neuro Engine Core)"
                        ).forEach { feature ->
                            val contains = draft.features.contains(feature)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (contains) viewModel.removeFeatureFromDraftOS(feature)
                                        else viewModel.addFeatureToDraftOS(feature)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = contains, onCheckedChange = {
                                    if (contains) viewModel.removeFeatureFromDraftOS(feature)
                                    else viewModel.addFeatureToDraftOS(feature)
                                })
                                Text(feature, color = PureWhite, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(trans("debug_section"), color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${trans("bugs_found")}: ${draft.bugsCount}", color = RetroOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("${trans("os_quality")}: $bugScore%", color = BioGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.smashBug() },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                                enabled = draft.bugsCount > 0,
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(trans("smash_bug_action"), fontSize = 10.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.publishDraftOS() },
                                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                                enabled = draft.bugsCount == 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(trans("publish_os"), fontSize = 11.sp, color = SpaceBlack, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.cancelDraftOS() },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Отмена (Cancel)", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // List of all completed Custom OS Systems registered
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Text(trans("all_os_list"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        if (state.customOSList.isEmpty()) {
            item {
                Text(trans("no_custom_os"), color = SoftGreyText, fontSize = 12.sp)
            }
        } else {
            items(state.customOSList) { customOS ->
                val osColor = Color(android.graphics.Color.parseColor(customOS.themeColorHex))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDark),
                    border = BorderStroke(1.dp, osColor)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(customOS.name, color = osColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Q: ${customOS.qualityScore}%", color = BioGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Platform: ${customOS.targetPlatform.displayName}", color = SoftGreyText, fontSize = 11.sp)
                        Text("Features: ${customOS.features.joinToString(", ")}", color = PureWhite, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun HRMarketingScreen(state: GameState, viewModel: GameViewModel, trans: (String) -> String) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                trans("management_title"),
                fontSize = 18.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }

        // HR staff panel list
        item {
            Text(trans("hr_team"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        items(state.employees) { emp ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(emp.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${trans("role")}: ${emp.role.displayName}", color = SoftGreyText, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberCyan.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("${trans("skill")} ${emp.skillLevel}/10", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${trans("stamina")}: ${emp.stamina}%", color = PureWhite, fontSize = 11.sp)
                    LinearProgressIndicator(
                        progress = { emp.stamina / 100.0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        color = if (emp.stamina > 40) BioGreen else DangerRed,
                        trackColor = CardDark,
                    )
                    Text("${trans("salary")}: $${emp.dailySalary}", color = SoftGreyText, fontSize = 11.sp)
                    Text("Действие: ${emp.currentActivity}", color = BrightGold, fontSize = 11.sp)

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.restEmployee(emp.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CardDark),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Text(trans("action_rest"), fontSize = 9.sp, color = PureWhite)
                        }
                        Button(
                            onClick = { viewModel.trainEmployee(emp.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            enabled = state.cash >= 500 && emp.skillLevel < 10,
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Text(trans("action_train"), fontSize = 9.sp, color = SpaceBlack)
                        }
                    }
                }
            }
        }

        // Marketing Campaign block
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Text(trans("marketing_camp"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        item {
            // Preset campaigns available
            val presetCampaigns = listOf(
                MarketingCampaign("cam_1", "Социальные влиятельные лица (Social Influencers)", 150, 5, 5, 0.8),
                MarketingCampaign("cam_2", "Технический журнал PR (Tech Magazine)", 300, 7, 7, 1.4),
                MarketingCampaign("cam_3", "Глобальная конференция (Expo Tech 2026)", 1000, 8, 8, 4.5)
            )

            presetCampaigns.forEach { promo ->
                val activeMatch = state.activeCampaigns.firstOrNull { it.id == promo.id }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateDark),
                    border = BorderStroke(1.dp, if (activeMatch != null) BioGreen else BoundaryGrey)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(promo.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Стоимость: $${promo.dailyCost}/сутки", color = SoftGreyText, fontSize = 11.sp)
                            Text("Прирост акций: +${promo.marketShareBoostPercent}% ежедневно", color = CyberCyan, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (activeMatch != null) {
                                Text("${trans("campaign_active")} (${activeMatch.daysRemaining}d left)", color = BioGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Button(
                                    onClick = { viewModel.startCampaign(promo) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                    enabled = state.cash >= promo.dailyCost,
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(trans("start_campaign"), fontSize = 10.sp, color = SpaceBlack)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Direct logistics contracts signatures section
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Text(trans("contracts_manufacturers"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        item {
            val presetContracts = listOf(
                SupplyContract("con_1", "Inter-Core", 15, 10, 10, 1200, ComponentTier.MID),
                SupplyContract("con_2", "A-M-D", 20, 15, 15, 2000, ComponentTier.HIGH),
                SupplyContract("con_3", "Nvidia-X", 25, 20, 20, 4500, ComponentTier.ULTRA)
            )

            presetContracts.forEach { treaty ->
                val alreadySigned = state.activeContracts.any { it.brandName == treaty.brandName }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateDark),
                    border = BorderStroke(1.dp, if (alreadySigned) BioGreen else BoundaryGrey)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${treaty.brandName} Silicon Agreement", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${trans("contract_cost")}: $${treaty.contractFee}", color = SoftGreyText, fontSize = 11.sp)
                            Text("Скидка: -${treaty.discountPercent}% на чипы бренда", color = BioGreen, fontSize = 11.sp)
                            Text("${trans("duration")}: ${treaty.durationDays} суток", color = SoftGreyText, fontSize = 11.sp)
                        }
                        if (alreadySigned) {
                            Text(trans("contract_active"), color = BioGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        } else {
                            Button(
                                onClick = { viewModel.signSupplierContract(treaty) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                enabled = state.cash >= treaty.contractFee,
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(trans("sign_contract"), fontSize = 10.sp, color = SpaceBlack)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricsScreen(state: GameState, viewModel: GameViewModel, trans: (String) -> String) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                trans("analytics_title"),
                fontSize = 18.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }

        // Daily Income Statement balance block
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(trans("income_statement"), color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Aggregate expenses versus income
                    val totalRevDays = state.financialHistory.sumOf { it.revenue }
                    val componentExps = state.financialHistory.sumOf { it.componentCosts }
                    val staffExps = state.financialHistory.sumOf { it.staffingCosts }
                    val marketingExps = state.financialHistory.sumOf { it.marketingCosts }
                    val netTotalProfit = totalRevDays - (componentExps + staffExps + marketingExps)

                    listOf(
                        trans("revenue") to "+$${String.format("%,d", totalRevDays)}",
                        trans("expense_components") to "-$${String.format("%,d", componentExps)}",
                        trans("expense_hr") to "-$${String.format("%,d", staffExps)}",
                        trans("expense_marketing") to "-$${String.format("%,d", marketingExps)}",
                        trans("net_profit") to "$${String.format("%,d", netTotalProfit)}"
                    ).forEach { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, color = SoftGreyText, fontSize = 13.sp)
                            Text(value, color = if (value.startsWith("+")) BioGreen else if (value.startsWith("-")) DangerRed else PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Business Logs ledger ledger
        item {
            Text(trans("financial_history"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        if (state.financialHistory.isEmpty()) {
            item {
                Text(trans("no_history"), color = SoftGreyText, fontSize = 12.sp)
            }
        } else {
            items(state.financialHistory.reversed()) { report ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("День ${report.day} отчетная сводка (Tick Report)", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("ФОТ: $${report.staffingCosts} | Маркетинг: $${report.marketingCosts}", color = SoftGreyText, fontSize = 11.sp)
                        }
                        Text(
                            text = if (report.netProfit >= 0) "+$${report.netProfit}" else "-$${kotlin.math.abs(report.netProfit)}",
                            color = if (report.netProfit >= 0) BioGreen else DangerRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(state: GameState, viewModel: GameViewModel, trans: (String) -> String) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Market shares visual pie-chart simulation row
        item {
            Text(
                trans("market_share_pie"),
                fontSize = 18.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .drawBehind {
                                // Draw stylized simulated ring donut chart matching shares values
                                val userShareAngle = (state.userMarketShare / 100.0) * 360.0
                                drawArc(CyberCyan, -90f, userShareAngle.toFloat(), false, style = Stroke(25f))

                                var currentAngle = -90f + userShareAngle.toFloat()
                                val peerColors = listOf(ElectricPurple, NeonPink, BrightGold, DangerRed)
                                state.rivalFirms.forEachIndexed { i, r ->
                                    val sweep = (r.marketShare / 100.0) * 360.0
                                    val col = peerColors[i % peerColors.size]
                                    drawArc(col, currentAngle, sweep.toFloat(), false, style = Stroke(25f))
                                    currentAngle += sweep.toFloat()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${String.format("%.1f", state.userMarketShare)}%", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Ваша Доля", color = SoftGreyText, fontSize = 10.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Legends list mapping indices to entities
                    Column {
                        LegendItem("Ваша Компания (You)", CyberCyan, state.userMarketShare)
                        val peerColors = listOf(ElectricPurple, NeonPink, BrightGold, DangerRed)
                        state.rivalFirms.forEachIndexed { i, r ->
                            LegendItem(r.name, peerColors[i % peerColors.size], r.marketShare)
                        }
                    }
                }
            }
        }

        // Rivals cards
        item {
            Text(trans("rivals_profile"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        items(state.rivalFirms) { r ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BoundaryGrey)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CardDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(r.logoText, color = NeonPink, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(r.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${trans("rating_label")}: ${r.customerRating} ★", color = SoftGreyText, fontSize = 11.sp)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$${String.format("%,d", r.capital)} NetWorth", color = BioGreen, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                        Text("${trans("competitor_champ")}: ${r.currentCampaign}", color = SoftGreyText, fontSize = 10.sp)
                    }
                }
            }
        }

        // Global Magnates Leaderboard Board
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Text(trans("leaderboard_title"), color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        items(state.topLeaderboard) { player ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = if (player.isUser) CyberCyan.copy(alpha = 0.15f) else CardDark),
                border = BorderStroke(1.dp, if (player.isUser) CyberCyan else Color.Transparent)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#${player.rank}",
                            color = if (player.isUser) CyberCyan else SoftGreyText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(player.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(player.companyName, color = SoftGreyText, fontSize = 11.sp)
                        }
                    }
                    Text(
                        text = "$${String.format("%,d", player.capital)}",
                        color = BioGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// --- HELPER COMPOSABLES ---

@Composable
fun LegendItem(label: String, color: Color, percentage: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, color = PureWhite, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text("${String.format("%.1f", percentage)}%", color = SoftGreyText, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun SpecIndicator(label: String, value: String, valueColor: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Text(label, color = SoftGreyText, fontSize = 10.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
    }
}
