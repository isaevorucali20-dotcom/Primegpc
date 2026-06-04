package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    
    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    // Active screen state (simulating tab navigation)
    private val _currentTab = MutableStateFlow("dashboard") // dashboard, workshop, shop, os_creator, metrics, hr_marketing, database
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    // Sub-screens/assembly focus
    private val _assemblyFocusSlot = MutableStateFlow<String?>(null)
    val assemblyFocusSlot: StateFlow<String?> = _assemblyFocusSlot.asStateFlow()

    // Stress testing states
    private val _isStressTesting = MutableStateFlow(false)
    val isStressTesting: StateFlow<Boolean> = _isStressTesting.asStateFlow()

    private val _stressTemp = MutableStateFlow(35)
    val stressTemp: StateFlow<Int> = _stressTemp.asStateFlow()

    private val _stressDraw = MutableStateFlow(0)
    val stressDraw: StateFlow<Int> = _stressDraw.asStateFlow()

    private val _stressPerf = MutableStateFlow(0)
    val stressPerf: StateFlow<Int> = _stressPerf.asStateFlow()

    private val _stressStatus = MutableStateFlow("IDLE") // IDLE, RUNNING, THERMAL_THROTTLE, BSOD_CRASH, SUCCESS
    val stressStatus: StateFlow<String> = _stressStatus.asStateFlow()

    // Custom OS Mini-game (Bug Smasher) State
    private val _osCreationInProgress = MutableStateFlow<CustomOS?>(null)
    val osCreationInProgress: StateFlow<CustomOS?> = _osCreationInProgress.asStateFlow()

    private val _bugSmasherScore = MutableStateFlow(100)
    val bugSmasherScore: StateFlow<Int> = _bugSmasherScore.asStateFlow()

    init {
        // Load persist state on startup
        viewModelScope.launch {
            val loadedState = repository.loadGame()
            _gameState.value = loadedState
            
            // If shop pricing catalog hasn't been established, set it on startup
            if (loadedState.rivalFirms.isEmpty()) {
                triggerNextDay(true)
            }
        }
    }

    fun setTab(tab: String) {
        _currentTab.value = tab
        // Cancel stress test when leaving workshop
        if (tab != "workshop") {
            stopStressTest()
        }
    }

    private fun saveCurrentState() {
        viewModelScope.launch {
            repository.saveGame(_gameState.value)
        }
    }

    fun setLanguage(lang: String) {
        _gameState.value = _gameState.value.copy(currentLanguage = lang)
        saveCurrentState()
    }

    fun setCompanyName(name: String) {
        if (name.isNotBlank()) {
            _gameState.value = _gameState.value.copy(companyName = name)
            saveCurrentState()
        }
    }

    // --- LOGISTICS & PROCUREMENT ---
    // Purchase a part from the store
    fun purchaseComponent(part: GameComponent) {
        val state = _gameState.value
        val adjustedPrice = part.cost // The cost is already altered by market trends & contracts
        if (state.cash >= adjustedPrice) {
            val updatedInventory = state.inventory.toMutableList().apply { add(part.copy(id = part.id + "_" + Random.nextInt(10000, 99999))) }
            _gameState.value = state.copy(
                cash = state.cash - adjustedPrice,
                inventory = updatedInventory
            )
            saveCurrentState()
        }
    }

    // Sell a part from inventory
    fun sellComponent(part: GameComponent) {
        val state = _gameState.value
        val sellPrice = (part.cost * 0.65).toInt() // Sell value is 65% of current market price
        val updatedInventory = state.inventory.toMutableList().apply { remove(part) }
        _gameState.value = state.copy(
            cash = state.cash + sellPrice,
            inventory = updatedInventory
        )
        saveCurrentState()
    }

    // --- CUSTOM WORKSHOP DEVICE ASSEMBLY ---
    fun startNewAssembly(type: DeviceType, name: String) {
        val emptySlots = when (type) {
            DeviceType.PC -> mapOf("CASE" to null, "MOTHERBOARD" to null, "CPU" to null, "GPU" to null, "COOLING" to null, "RAM" to null, "STORAGE" to null, "PSU" to null)
            DeviceType.PHONE -> mapOf("FRAME" to null, "SCREEN" to null, "SOC" to null, "RAM" to null, "STORAGE" to null, "BATTERY" to null, "CAMERA" to null)
            DeviceType.LAPTOP -> mapOf("LAPTOP_CHASSIS" to null, "SCREEN" to null, "MOBILE_CPU" to null, "MOBILE_GPU" to null, "COOLING" to null, "RAM" to null, "STORAGE" to null, "BATTERY" to null)
            DeviceType.CONSOLE -> mapOf("CONSOLE_SHELL" to null, "UNIFIED_BOARD" to null, "CONSOLE_SOC" to null, "THERMAL_UNIT" to null, "RAM" to null, "STORAGE" to null)
        }
        val deviceName = if (name.isBlank()) "Custom ${type.displayName}" else name
        _gameState.value = _gameState.value.copy(
            currentDeviceInAssembly = DeviceAssembly(
                id = "assembly_" + Random.nextInt(1000, 9999),
                type = type,
                name = deviceName,
                slots = emptySlots
            )
        )
        _assemblyFocusSlot.value = null
        stopStressTest()
        saveCurrentState()
    }

    fun selectAssemblySlot(slot: String?) {
        _assemblyFocusSlot.value = slot
    }

    // Install component into active slot
    fun installComponentToAssembly(part: GameComponent) {
        val state = _gameState.value
        val currentDevice = state.currentDeviceInAssembly ?: return
        val currentSlot = _assemblyFocusSlot.value ?: return

        // Take from inventory
        val updatedInventory = state.inventory.toMutableList().apply { remove(part) }

        // If slot already had a part, return it to inventory
        val existingPart = currentDevice.slots[currentSlot]
        if (existingPart != null) {
            updatedInventory.add(existingPart)
        }

        val updatedSlots = currentDevice.slots.toMutableMap().apply {
            put(currentSlot, part)
        }

        // Recalculate specs
        var power = 0
        var heating = 0
        var perfSum = 0
        var costSum = 0
        updatedSlots.values.filterNotNull().forEach {
            power += it.powerDrawWatts
            heating += it.heatGenCelsius
            perfSum += it.performance
            costSum += it.cost
        }

        val coolingPower = updatedSlots.values.filterNotNull().firstOrNull { it.type == ComponentType.COOLING || it.type == ComponentType.THERMAL_UNIT }?.performance ?: 15
        val adjustedHeating = (heating - (coolingPower * 1.5)).toInt().coerceAtLeast(30)

        val updatedDevice = currentDevice.copy(
            slots = updatedSlots,
            totalPerformance = perfSum,
            totalPowerWattage = power,
            totalHeatCelsius = adjustedHeating,
            priceCost = costSum
        )

        _gameState.value = state.copy(
            currentDeviceInAssembly = updatedDevice,
            inventory = updatedInventory
        )
        _assemblyFocusSlot.value = null
        stopStressTest()
        saveCurrentState()
    }

    // Remove part from active slot
    fun uninstallComponentFromSlot(slot: String) {
        val state = _gameState.value
        val currentDevice = state.currentDeviceInAssembly ?: return
        val existingPart = currentDevice.slots[slot] ?: return

        val updatedInventory = state.inventory.toMutableList().apply { add(existingPart) }
        val updatedSlots = currentDevice.slots.toMutableMap().apply { put(slot, null) }

        var power = 0
        var heating = 0
        var perfSum = 0
        var costSum = 0
        updatedSlots.values.filterNotNull().forEach {
            power += it.powerDrawWatts
            heating += it.heatGenCelsius
            perfSum += it.performance
            costSum += it.cost
        }

        val updatedDevice = currentDevice.copy(
            slots = updatedSlots,
            totalPerformance = perfSum,
            totalPowerWattage = power,
            totalHeatCelsius = heating,
            priceCost = costSum,
            pasteApplied = false,
            screwsSecured = false
        )

        _gameState.value = state.copy(
            currentDeviceInAssembly = updatedDevice,
            inventory = updatedInventory
        )
        stopStressTest()
        saveCurrentState()
    }

    fun applyThermalPaste() {
        val state = _gameState.value
        val currentDevice = state.currentDeviceInAssembly ?: return
        _gameState.value = state.copy(
            currentDeviceInAssembly = currentDevice.copy(pasteApplied = true)
        )
        saveCurrentState()
    }

    fun secureScrews() {
        val state = _gameState.value
        val currentDevice = state.currentDeviceInAssembly ?: return
        _gameState.value = state.copy(
            currentDeviceInAssembly = currentDevice.copy(screwsSecured = true)
        )
        saveCurrentState()
    }

    fun installOSOnAssembly(osName: String) {
        val state = _gameState.value
        val currentDevice = state.currentDeviceInAssembly ?: return
        _gameState.value = state.copy(
            currentDeviceInAssembly = currentDevice.copy(installedOSName = osName)
        )
        saveCurrentState()
    }

    fun cancelActiveAssembly() {
        val state = _gameState.value
        val currentDevice = state.currentDeviceInAssembly ?: return
        
        // Return components back to inventory
        val updatedInventory = state.inventory.toMutableList()
        currentDevice.slots.values.filterNotNull().forEach { updatedInventory.add(it) }

        _gameState.value = state.copy(
            currentDeviceInAssembly = null,
            inventory = updatedInventory
        )
        _assemblyFocusSlot.value = null
        stopStressTest()
        saveCurrentState()
    }

    fun completeDeviceAssembly() {
        val state = _gameState.value
        val currentDevice = state.currentDeviceInAssembly ?: return
        // Must contain motherboard/board, CPU/SoC, and other essential slots (RAM, Storage, Frame/Shell) to be completed
        val criticalSlotsEmpty = currentDevice.slots.filter { e -> 
            e.key == "CPU" || e.key == "SOC" || e.key == "RAM" || e.key == "STORAGE" || e.key == "MOTHERBOARD" || e.key == "UNIFIED_BOARD"
        }.any { it.value == null }
        
        if (criticalSlotsEmpty) return // Cannot complete if missing core modules

        _gameState.value = state.copy(
            currentDeviceInAssembly = currentDevice.copy(isAssembled = true),
            globalStatistics = state.globalStatistics.copy(
                totalDevicesAssembled = state.globalStatistics.totalDevicesAssembled + 1
            )
        )
        stopStressTest()
        saveCurrentState()
    }

    // --- STRESS TESTING SIMULATOR ---
    fun startStressTest() {
        val currentDevice = _gameState.value.currentDeviceInAssembly ?: return
        if (currentDevice.slots.values.any { it == null }) {
            _stressStatus.value = "ERR_MISSING_COMPONENTS"
            return
        }
        
        _isStressTesting.value = true
        _stressStatus.value = "RUNNING"
        _stressTemp.value = 35
        _stressDraw.value = 0
        _stressPerf.value = 0

        // Run step-by-step benchmark simulation tick
        viewModelScope.launch {
            var counter = 0
            val maxPower = currentDevice.totalPowerWattage
            val finalTargetTemp = currentDevice.totalHeatCelsius
            val psuCapacity = currentDevice.slots["PSU"]?.powerDrawWatts ?: if (currentDevice.type == DeviceType.PC) 350 else 9999

            while (_isStressTesting.value && counter < 15) {
                kotlinx.coroutines.delay(400)
                counter++

                // Power consumption pushes up
                val powerStep = (maxPower * (counter / 15.0)).toInt()
                _stressDraw.value = powerStep

                // Thermal mechanics
                var targetStateTemp = 35 + ((finalTargetTemp - 35) * (counter / 15.0)).toInt()
                
                // Penalty if no thermal paste
                if (!currentDevice.pasteApplied) {
                    targetStateTemp += 35
                }
                // Penalty if physical screws loose
                if (!currentDevice.screwsSecured) {
                    targetStateTemp += 15
                }

                _stressTemp.value = targetStateTemp

                // Performance pushes
                _stressPerf.value = (currentDevice.totalPerformance * (counter / 15.0)).toInt()

                // Fail conditions
                if (powerStep > psuCapacity && currentDevice.type == DeviceType.PC) {
                    _stressStatus.value = "BSOD_SHORT_CIRCUIT_PSU"
                    _stressTemp.value = 100
                    _isStressTesting.value = false
                    break
                }

                if (targetStateTemp >= 95 && targetStateTemp < 110) {
                    _stressStatus.value = "THERMAL_THROTTLE"
                    // Throttling halves performance
                    _stressPerf.value = (_stressPerf.value * 0.5).toInt()
                } else if (targetStateTemp >= 110) {
                    _stressStatus.value = "BSOD_MELTDOWN"
                    _isStressTesting.value = false
                    
                    // Track max temperature achieved
                    val maxStats = if (targetStateTemp > _gameState.value.globalStatistics.maximumStressTempReached) {
                        _gameState.value.globalStatistics.copy(maximumStressTempReached = targetStateTemp)
                    } else _gameState.value.globalStatistics
                    _gameState.value = _gameState.value.copy(globalStatistics = maxStats)
                    break
                }
            }

            if (_isStressTesting.value) {
                _stressStatus.value = "SUCCESS"
                _isStressTesting.value = false
                val maxStats = if (_stressTemp.value > _gameState.value.globalStatistics.maximumStressTempReached) {
                    _gameState.value.globalStatistics.copy(maximumStressTempReached = _stressTemp.value)
                } else _gameState.value.globalStatistics
                _gameState.value = _gameState.value.copy(globalStatistics = maxStats)
            }
        }
    }

    fun stopStressTest() {
        _isStressTesting.value = false
        _stressStatus.value = "IDLE"
        _stressTemp.value = 35
        _stressDraw.value = 0
        _stressPerf.value = 0
    }

    // --- OPERATING SYSTEM DEVELOPER ---
    fun initNewOSDesign(name: String, kernel: KernelType, platform: DeviceType, themeHex: String) {
        val emptyOS = CustomOS(
            id = "os_" + Random.nextInt(100, 999),
            name = if (name.isBlank()) "CosmicOS v1" else name,
            kernelType = kernel,
            targetPlatform = platform,
            themeColorHex = themeHex,
            features = emptyList(),
            bugsCount = Random.nextInt(4, 15),
            qualityScore = 40
        )
        _osCreationInProgress.value = emptyOS
        _bugSmasherScore.value = 40
    }

    fun addFeatureToDraftOS(feature: String) {
        val current = _osCreationInProgress.value ?: return
        if (!current.features.contains(feature)) {
            val updated = current.copy(
                features = current.features + feature,
                bugsCount = current.bugsCount + Random.nextInt(2, 6)
            )
            _osCreationInProgress.value = updated
        }
    }

    fun removeFeatureFromDraftOS(feature: String) {
        val current = _osCreationInProgress.value ?: return
        if (current.features.contains(feature)) {
            val updated = current.copy(
                features = current.features - feature,
                bugsCount = (current.bugsCount - Random.nextInt(2, 4)).coerceAtLeast(0)
            )
            _osCreationInProgress.value = updated
        }
    }

    fun smashBug() {
        val current = _osCreationInProgress.value ?: return
        if (current.bugsCount > 0) {
            val newBugs = current.bugsCount - 1
            val newScore = (current.qualityScore + 6).coerceAtSize(100)
            _osCreationInProgress.value = current.copy(bugsCount = newBugs, qualityScore = newScore)
            _bugSmasherScore.value = newScore
            _gameState.value = _gameState.value.copy(
                globalStatistics = _gameState.value.globalStatistics.copy(
                    totalBugsSmashed = _gameState.value.globalStatistics.totalBugsSmashed + 1
                )
            )
        }
    }

    private fun Int.coerceAtSize(max: Int): Int {
        return if (this > max) max else this
    }

    fun publishDraftOS() {
        val current = _osCreationInProgress.value ?: return
        val finalOS = current.copy(
            marketSensation = (current.features.size * 15) + current.qualityScore / 2
        )
        val state = _gameState.value
        _gameState.value = state.copy(
            customOSList = state.customOSList + finalOS,
            globalStatistics = state.globalStatistics.copy(
                osSensationRating = (state.globalStatistics.osSensationRating + finalOS.marketSensation).coerceAtLeast(0)
            )
        )
        _osCreationInProgress.value = null
        saveCurrentState()
    }

    fun cancelDraftOS() {
        _osCreationInProgress.value = null
    }

    // --- REPAIR ORDERS SYSTEM ---
    fun acceptOrder(order: RepairOrder) {
        val state = _gameState.value
        // Max 4 active orders
        if (state.activeOrders.size >= 4) return
        
        val updatedFeed = state.activeOrders.toMutableList().apply { add(order) }
        _gameState.value = state.copy(
            activeOrders = updatedFeed
        )
        // Refresh assembly with standard parts from the client's broken device if we want
        _gameState.value = _gameState.value.copy(
            currentDeviceInAssembly = order.rawTargetDevice.copy(id = "client_repair_" + order.id)
        )
        saveCurrentState()
    }

    fun rejectOrder(order: RepairOrder) {
        // Just empty or clear from list
    }

    fun submitCompletedOrder(orderId: String) {
        val state = _gameState.value
        val order = state.activeOrders.firstOrNull { it.id == orderId } ?: return
        val finishedDevice = state.currentDeviceInAssembly ?: return

        // Evaluate device
        val performanceOk = finishedDevice.totalPerformance >= order.requiredMinPerformance
        val isFullAssembled = finishedDevice.isAssembled && finishedDevice.screwsSecured && finishedDevice.pasteApplied
        val osOk = if (order.minOSRequired != null) finishedDevice.installedOSName == order.minOSRequired else true

        if (performanceOk && isFullAssembled && osOk) {
            // Rewards
            val bonusRep = if (finishedDevice.totalPerformance > order.requiredMinPerformance + 30) 0.5 else 0.2
            val finalRating = (state.customerRating + bonusRep).coerceIn(1.0, 5.0)

            // Grant XP
            var newExp = state.exp + order.experienceReward
            var newLevel = state.levelHex
            var xpNeeded = state.expToNextLevel
            if (newExp >= xpNeeded) {
                newExp -= xpNeeded
                newLevel++
                xpNeeded = (xpNeeded * 1.5).toInt()
            }

            val updatedOrders = state.activeOrders.toMutableList().apply { remove(order) }

            // Add financial record
            val currentDay = state.shopDay
            val report = FinancialReport(
                day = currentDay,
                revenue = order.paymentCash,
                componentCosts = 0, // already paid
                staffingCosts = 0,
                marketingCosts = 0,
                netProfit = order.paymentCash
            )

            _gameState.value = state.copy(
                cash = state.cash + order.paymentCash,
                exp = newExp,
                levelHex = newLevel,
                expToNextLevel = xpNeeded,
                customerRating = finalRating,
                activeOrders = updatedOrders,
                currentDeviceInAssembly = null, // clear assembling bay
                financialHistory = state.financialHistory + report,
                globalStatistics = state.globalStatistics.copy(
                    totalOrdersCompleted = state.globalStatistics.totalOrdersCompleted + 1,
                    totalRevenueEarned = state.globalStatistics.totalRevenueEarned + order.paymentCash
                )
            )
            saveCurrentState()
        }
    }

    // Direct sale of stock custom devices to general public for cash
    fun sellDeviceToPublic() {
        val state = _gameState.value
        val device = state.currentDeviceInAssembly ?: return
        if (!device.isAssembled) return

        // Dynamic formula for device value based on premium tier and OS integrated
        val baseMultiplier = when (device.type) {
            DeviceType.PC -> 1.8
            DeviceType.PHONE -> 1.5
            DeviceType.LAPTOP -> 1.7
            DeviceType.CONSOLE -> 1.4
        }

        // Custom OS premium licensing bonus
        val customOSBonus = state.customOSList.firstOrNull { it.name == device.installedOSName }
        val osLicensingPremium = if (customOSBonus != null) {
            (customOSBonus.qualityScore * 4) + (customOSBonus.marketSensation * 2)
        } else if (device.installedOSName != "FreeDOS") {
            -15 // Standard OS license costs money, reducing profit margins
        } else {
            0
        }

        val designCostValue = device.priceCost
        val salePrice = (designCostValue * baseMultiplier).toInt() + osLicensingPremium + (state.customerRating * 80).toInt()

        val report = FinancialReport(
            day = state.shopDay,
            revenue = salePrice,
            componentCosts = designCostValue,
            staffingCosts = 0,
            marketingCosts = 0,
            netProfit = salePrice - designCostValue
        )

        _gameState.value = state.copy(
            cash = state.cash + salePrice,
            currentDeviceInAssembly = null,
            financialHistory = state.financialHistory + report,
            globalStatistics = state.globalStatistics.copy(
                totalDevicesSold = state.globalStatistics.totalDevicesSold + 1,
                totalRevenueEarned = state.globalStatistics.totalRevenueEarned + salePrice
            )
        )
        saveCurrentState()
    }

    // --- LOGISTICS, HR, MARKETING CAMPAIGNS & CONTRACTS ---
    fun startCampaign(com: MarketingCampaign) {
        val state = _gameState.value
        if (state.cash >= com.dailyCost) {
            _gameState.value = state.copy(
                cash = state.cash - com.dailyCost,
                activeCampaigns = state.activeCampaigns + com
            )
            saveCurrentState()
        }
    }

    fun signSupplierContract(contract: SupplyContract) {
        val state = _gameState.value
        if (state.cash >= contract.contractFee) {
            _gameState.value = state.copy(
                cash = state.cash - contract.contractFee,
                activeContracts = state.activeContracts + contract
            )
            saveCurrentState()
        }
    }

    fun restEmployee(empId: String) {
        val state = _gameState.value
        val updated = state.employees.map {
            if (it.id == empId) {
                it.copy(stamina = 100, currentActivity = "Отдых (Resting)")
            } else it
        }
        _gameState.value = state.copy(employees = updated)
        saveCurrentState()
    }

    fun trainEmployee(empId: String) {
        val state = _gameState.value
        val cost = 500
        if (state.cash >= cost) {
            val updated = state.employees.map {
                if (it.id == empId && it.skillLevel < 10) {
                    it.copy(skillLevel = it.skillLevel + 1, dailySalary = (it.dailySalary * 1.25).toInt(), stamina = (it.stamina - 20).coerceAtLeast(10))
                } else it
            }
            _gameState.value = state.copy(
                cash = state.cash - cost,
                employees = updated
            )
            saveCurrentState()
        }
    }

    // --- NEXT DAY ENGINE (State Machine & Market Updates) ---
    fun triggerNextDay(isFirstLoad: Boolean = false) {
        viewModelScope.launch {
            val state = _gameState.value
            val nextDay = if (isFirstLoad) state.shopDay else state.shopDay + 1

            // 1. Employee salaries and stamina decrease
            var totalStaffCost = 0
            val updatedEmployees = state.employees.map { emp ->
                if (emp.currentActivity == "Отдых (Resting)") {
                    emp.copy(stamina = 100, currentActivity = "Idle")
                } else {
                    totalStaffCost += emp.dailySalary
                    val finalStam = (emp.stamina - emp.fatigueRate).coerceAtLeast(0)
                    val activity = if (finalStam < 15) "Устал (Fatigued)" else "Работает (Working)"
                    emp.copy(stamina = finalStam, currentActivity = activity)
                }
            }

            // 2. Active campaigns impact market share
            var campaignCost = 0
            var shareBoost = 0.0
            val activeCampaignsRemaining = state.activeCampaigns.mapNotNull { cam ->
                campaignCost += cam.dailyCost
                shareBoost += cam.marketShareBoostPercent
                if (cam.daysRemaining > 1) {
                    cam.copy(daysRemaining = cam.daysRemaining - 1)
                } else null
            }

            // 3. User Market Share adjustments based on rating, campaigns, and rival activities
            val baseRatingBoost = (state.customerRating - 3.5) * 0.4
            val calculatedShare = (state.userMarketShare + shareBoost + baseRatingBoost).coerceIn(3.0, 75.0)

            // 4. Competitor progress updates
            val baseNetWorthMultiplier = 1.05 + (Random.nextDouble(-0.04, 0.08))
            val updatedRivals = state.rivalFirms.map { comp ->
                val growth = (comp.capital * (baseNetWorthMultiplier - 1.0)).toInt()
                val currentShare = (comp.marketShare * (1.0 - (shareBoost / 150.0))).coerceIn(5.0, 60.0)
                comp.copy(
                    capital = comp.capital + growth,
                    marketShare = currentShare
                )
            }

            // 5. Leaderboard sorting
            val initialLeaderList = mutableListOf<LeaderboardPlayer>()
            updatedRivals.forEachIndexed { idx, rivalCompany ->
                initialLeaderList.add(LeaderboardPlayer("rival_$idx", 0, rivalCompany.name, rivalCompany.capital, rivalCompany.name))
            }
            // Add user to leaderboard sorting
            initialLeaderList.add(LeaderboardPlayer("user", 0, "Игрок (Вы)", state.cash, state.companyName, isUser = true))
            val sortedList = initialLeaderList.sortedByDescending { it.capital }.mapIndexed { idx, player ->
                player.copy(rank = idx + 1)
            }

            // 6. Components pricing updates (Dynamic Price Shock & Supplier Contracts discount)
            val updatedActiveContracts = state.activeContracts.mapNotNull { con ->
                if (con.activeDaysRemaining > 1) {
                    con.copy(activeDaysRemaining = con.activeDaysRemaining - 1)
                } else null
            }

            // Generate daily headlines & demand modifiers
            val (newHeadline, newDetail, priceMod) = generateMarketNews(nextDay)

            // Let's generate a full catalog with adjusted prices
            val componentsBaseList = repository.generatePreloadedComponents()
            val finalShopOffers = componentsBaseList.map { part ->
                // Apply macro market shift
                var costMultiplier = priceMod
                
                // Tech advancement: Old parts drop in value slightly as days go on
                if (part.tier == ComponentTier.ENTRY && nextDay > 10) {
                    costMultiplier -= 0.15
                }
                if (part.tier == ComponentTier.MID && nextDay > 20) {
                    costMultiplier -= 0.10
                }

                // Apply supplier contract discount
                val matchContract = updatedActiveContracts.firstOrNull { it.brandName == part.brand || it.requiredTier == part.tier }
                if (matchContract != null) {
                    costMultiplier -= (matchContract.discountPercent / 100.0)
                }

                val finalCost = (part.originalPrice * costMultiplier.coerceAtLeast(0.40)).toInt()
                part.copy(cost = finalCost)
            }

            // 7. Tick Repair Orders (Days Left - 1)
            val updatedOrders = state.activeOrders.mapNotNull { order ->
                if (order.daysRemaining > 1) {
                    order.copy(daysRemaining = order.daysRemaining - 1)
                } else {
                    // Missed deadline penalty
                    _gameState.value = _gameState.value.copy(
                        cash = (_gameState.value.cash - 1000).coerceAtLeast(0),
                        customerRating = (_gameState.value.customerRating - 0.5).coerceIn(1.0, 5.0)
                    )
                    null // failed and vanished
                }
            }

            // 8. Generate 3 brand new random contract repair proposals
            val generatedNewOrders = generateRandomCustomerOrders(nextDay, state.levelHex)

            // 9. Process financial report for the day
            val dayEndingReport = FinancialReport(
                day = nextDay,
                revenue = 0, // daily tick shows expenses, revenue recorded live
                componentCosts = 0,
                staffingCosts = totalStaffCost,
                marketingCosts = campaignCost,
                netProfit = -(totalStaffCost + campaignCost)
            )

            // Final state transition safely
            _gameState.value = state.copy(
                shopDay = nextDay,
                cash = if (isFirstLoad) state.cash else (state.cash - (totalStaffCost + campaignCost)).coerceAtLeast(0),
                employees = updatedEmployees,
                activeCampaigns = activeCampaignsRemaining,
                userMarketShare = calculatedShare,
                rivalFirms = updatedRivals,
                topLeaderboard = sortedList,
                activeContracts = updatedActiveContracts,
                activeOrders = updatedOrders,
                financialHistory = state.financialHistory + dayEndingReport,
                currentNewsHeadline = newHeadline,
                currentNewsDetail = newDetail,
                // Replace general shop item pricing in system through preloads custom lists
                inventory = if (isFirstLoad) state.inventory else state.inventory // keep client items intact
            )

            // Store catalog update in inventory temporarily or let UI read live preloads with day modification
            saveCurrentState()
        }
    }

    private fun generateMarketNews(day: Int): Triple<String, String, Double> {
        val events = listOf(
            Triple(
                "Бум майнинга криптовалют!",
                "Дефицит высокопроизводительных видеокарт! Цены на GPU выросли на +80%.",
                1.8
            ),
            Triple(
                "Крупный прорыв кремниевых фабрик!",
                "Новые нанотехнологии увеличили выпуск пластин. Все комплектующие дешевле на -20%!",
                0.8
            ),
            Triple(
                "Логистический коллапс в океанском проливе.",
                "Транспортные контейнеры стоят в очереди. Детали экранов и процессоры подорожали на +30%.",
                1.3
            ),
            Triple(
                "Выставка технологий Tech-Expo 2026 в самом разгаре!",
                "Спрос на игровые приставки и флагманские телефоны на пике. Цены компонентов соразмерно выросли на +15%.",
                1.15
            ),
            Triple(
                "Мировое затишье поставок.",
                "Связи налажены, цены комфортны для бизнеса и мастерских.",
                1.0
            )
        )
        // Pick semi-random event based on day code or seed
        val index = (day + Random.nextInt(0, 10)) % events.size
        return events[index]
    }

    private fun generateRandomCustomerOrders(day: Int, playerLevel: Int): List<RepairOrder> {
        val clientNames = listOf("Иван", "Алексей", "Дмитрий", "Ольга", "Мария", "Екатерина", "Михаил", "Анна")
        val problemsPC = listOf(
            "Старая видеокарта сгорела, соберите мне мощную конфигурацию ПК.",
            "Компьютер перегревается при запуске программ. Нужен апгрейд систем охлаждения.",
            "Сборка бюджетного компьютера для учебы сыну."
        )
        val problemsPhone = listOf(
            "Телефон упал и разбит экран. Также нужно заменить аккумулятор для автономности.",
            "Мобильный процессор тормозит в играх, требуется топовый SoC."
        )

        val ordersList = mutableListOf<RepairOrder>()

        // We generate one PC order and one Phone/Laptop order
        val name1 = clientNames[Random.nextInt(clientNames.size)]
        val isPc = Random.nextBoolean()

        if (isPc) {
            val cpuReq = generatePlaceholderComponent("cpu_r5_mid", ComponentType.CPU, 55)
            val baseTarget = DeviceAssembly("repair_pc_$day", DeviceType.PC, "Client PC")
            ordersList.add(RepairOrder(
                id = "ord_" + Random.nextInt(100, 999),
                customerName = name1,
                deviceType = DeviceType.PC,
                issueDescription = problemsPC[Random.nextInt(problemsPC.size)],
                requiredMinPerformance = 120 + (playerLevel * 20),
                rawTargetDevice = baseTarget,
                paymentCash = 900 + (playerLevel * 400),
                experienceReward = 250,
                daysRemaining = 4
            ))
        } else {
            val baseTarget = DeviceAssembly("repair_phone_$day", DeviceType.PHONE, "Client Phone")
            ordersList.add(RepairOrder(
                id = "ord_" + Random.nextInt(100, 999),
                customerName = name1,
                deviceType = DeviceType.PHONE,
                issueDescription = problemsPhone[Random.nextInt(problemsPhone.size)],
                requiredMinPerformance = 80 + (playerLevel * 15),
                rawTargetDevice = baseTarget,
                paymentCash = 600 + (playerLevel * 250),
                experienceReward = 150,
                daysRemaining = 3
            ))
        }
        return ordersList
    }

    private fun generatePlaceholderComponent(id: String, type: ComponentType, perf: Int): GameComponent {
        return GameComponent(id, type, "Base Core Part", "Generic", 100, 100, perf, 50, 45, "Universal", "Placeholder component description")
    }

    fun getShopCatalogWithDayPrice(): List<GameComponent> {
        // Evaluate price modifying based on day index
        val componentsBase = repository.generatePreloadedComponents()
        val day = _gameState.value.shopDay
        val (_, _, priceMod) = generateMarketNews(day)
        
        return componentsBase.map { part ->
            var finalMod = priceMod
            
            // Age decay
            if (part.tier == ComponentTier.ENTRY && day > 8) finalMod -= 0.15
            if (part.tier == ComponentTier.MID && day > 15) finalMod -= 0.10

            // Contract discounts
            val match = _gameState.value.activeContracts.firstOrNull { it.brandName == part.brand || it.requiredTier == part.tier }
            if (match != null) {
                finalMod -= (match.discountPercent / 100.0)
            }

            val finalCost = (part.originalPrice * finalMod.coerceAtLeast(0.35)).toInt()
            part.copy(cost = finalCost)
        }
    }
}
