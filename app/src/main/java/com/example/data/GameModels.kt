package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GameComponent(
    val id: String,
    val type: ComponentType,
    val name: String,
    val brand: String,
    val cost: Int,
    val originalPrice: Int, // Basis price before supply-demand shock
    val performance: Int, // Spec performance rating (e.g. 1-100)
    val powerDrawWatts: Int,
    val heatGenCelsius: Int,
    val slotCompatibility: String, // e.g. "AM5", "PCIe5", "DDR5", "M.2", "ATX"
    val description: String,
    val tier: ComponentTier = ComponentTier.MID
)

enum class ComponentTier {
    ENTRY, MID, HIGH, ULTRA
}

enum class ComponentType {
    // Shared / Universal Components
    RAM, STORAGE, BATTERY, SCREEN, OS_LICENSE, COOLING,
    // PC Specific
    CASE, MOTHERBOARD, CPU, GPU, PSU,
    // Phone Specific
    FRAME, SOC, CAMERA,
    // Laptop Specific
    LAPTOP_CHASSIS, MOBILE_CPU, MOBILE_GPU,
    // Console Specific
    CONSOLE_SHELL, UNIFIED_BOARD, CONSOLE_SOC, THERMAL_UNIT
}

enum class DeviceType(val displayName: String) {
    PC("ПК (Desktop PC)"),
    PHONE("Смартфон (Smartphone)"),
    LAPTOP("Ноутбук (Laptop)"),
    CONSOLE("Консоль (Game Console)")
}

@JsonClass(generateAdapter = true)
data class DeviceAssembly(
    val id: String,
    val type: DeviceType,
    val name: String,
    val slots: Map<String, GameComponent?> = emptyMap(), // Key: slot name (e.g. "CPU"), Value: Selected Component
    val installedOSName: String = "FreeDOS",
    val isAssembled: Boolean = false,
    val pasteApplied: Boolean = false,
    val screwsSecured: Boolean = false,
    val totalPerformance: Int = 0,
    val totalPowerWattage: Int = 0,
    val totalHeatCelsius: Int = 0,
    val priceCost: Int = 0
)

@JsonClass(generateAdapter = true)
data class CustomOS(
    val id: String,
    val name: String,
    val kernelType: KernelType,
    val targetPlatform: DeviceType,
    val themeColorHex: String,
    val features: List<String> = emptyList(), // Multitasking, Sandbox, Cloud Sync, etc.
    val bugsCount: Int = 0,
    val qualityScore: Int = 100, // Out of 100
    val marketSensation: Int = 0 // Extra hype multiplier
)

enum class KernelType {
    MONOLITHIC, MICROKERNEL, HYBRID
}

@JsonClass(generateAdapter = true)
data class RepairOrder(
    val id: String,
    val customerName: String,
    val deviceType: DeviceType,
    val issueDescription: String,
    val requiredMinPerformance: Int,
    val rawTargetDevice: DeviceAssembly, // Device they sent for upgrade/repair
    val paymentCash: Int,
    val experienceReward: Int,
    val daysRemaining: Int,
    val isCompleted: Boolean = false,
    val minOSRequired: String? = null
)

@JsonClass(generateAdapter = true)
data class RivalCompany(
    val name: String,
    val logoText: String,
    val capital: Int,
    val marketShare: Double, // Percentage, e.g. 25.0
    val customerRating: Double, // Rating, e.g. 4.6
    val currentCampaign: String = "None"
)

@JsonClass(generateAdapter = true)
data class LeaderboardPlayer(
    val id: String,
    val rank: Int,
    val name: String,
    val capital: Int,
    val companyName: String,
    val isUser: Boolean = false
)

@JsonClass(generateAdapter = true)
data class StaffMember(
    val id: String,
    val name: String,
    val role: StaffRole,
    val skillLevel: Int, // 1 to 10
    val dailySalary: Int,
    val stamina: Int = 100,
    val fatigueRate: Int = 5,
    val currentActivity: String = "Idle"
)

enum class StaffRole(val displayName: String) {
    ASSEMBLER("Сборщик (Assembler)"),
    RESEARCHER("Исследователь (Researcher)"),
    MARKETER("Маркетолог (Marketer)"),
    TECH_SUPPORT("Техподдержка (Tech Support)")
}

@JsonClass(generateAdapter = true)
data class SupplyContract(
    val id: String,
    val brandName: String,
    val discountPercent: Int,
    val durationDays: Int,
    val activeDaysRemaining: Int,
    val contractFee: Int,
    val requiredTier: ComponentTier
)

@JsonClass(generateAdapter = true)
data class MarketingCampaign(
    val id: String,
    val name: String,
    val dailyCost: Int,
    val durationDays: Int,
    val daysRemaining: Int,
    val marketShareBoostPercent: Double
)

@JsonClass(generateAdapter = true)
data class FinancialReport(
    val day: Int,
    val revenue: Int,
    val componentCosts: Int,
    val staffingCosts: Int,
    val marketingCosts: Int,
    val platformFees: Int = 0,
    val netProfit: Int
)

@JsonClass(generateAdapter = true)
data class GameStatistics(
    val totalRevenueEarned: Int = 0,
    val totalDevicesAssembled: Int = 0,
    val totalDevicesSold: Int = 0,
    val totalOrdersCompleted: Int = 0,
    val totalBugsSmashed: Int = 0,
    val osSensationRating: Int = 0,
    val dynamicPriceVarianceRate: Double = 0.0,
    val maximumStressTempReached: Int = 0
)

@JsonClass(generateAdapter = true)
data class GameState(
    val shopDay: Int = 1,
    val currentLanguage: String = "RU", // "RU" or "EN"
    val companyName: String = "Silicon Empire",
    val cash: Int = 15000,
    val levelHex: Int = 1,
    val exp: Int = 0,
    val expToNextLevel: Int = 1000,
    val companyRanking: Int = 5,
    val customerRating: Double = 4.2, // 1.0 to 5.0
    val userMarketShare: Double = 10.0, // starting market share %
    val activeContracts: List<SupplyContract> = emptyList(),
    val activeCampaigns: List<MarketingCampaign> = emptyList(),
    val currentDeviceInAssembly: DeviceAssembly? = null,
    val activeOrders: List<RepairOrder> = emptyList(),
    val inventory: List<GameComponent> = emptyList(),
    val customOSList: List<CustomOS> = emptyList(),
    val employees: List<StaffMember> = emptyList(),
    val rivalFirms: List<RivalCompany> = emptyList(),
    val topLeaderboard: List<LeaderboardPlayer> = emptyList(),
    val financialHistory: List<FinancialReport> = emptyList(),
    val globalStatistics: GameStatistics = GameStatistics(),
    val currentNewsHeadline: String = "Рынок спокоен перед выпуском чипов нового поколения.",
    val currentNewsDetail: String = "Цены стабильны, поставки происходят в стандартном режиме."
)
