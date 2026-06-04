package com.example.data

import android.content.Context
import androidx.room.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Entity(tableName = "game_state")
data class GameStateEntity(
    @PrimaryKey val id: Int = 1,
    val stateJson: String
)

@Dao
interface GameStateDao {
    @Query("SELECT * FROM game_state WHERE id = 1 LIMIT 1")
    suspend fun getGameState(): GameStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveGameState(gameState: GameStateEntity)
}

@Database(entities = [GameStateEntity::class], version = 1, exportSchema = false)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameStateDao(): GameStateDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getDatabase(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "tech_empire_tycoon_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class GameRepository(private val context: Context) {
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
    private val dao = GameDatabase.getDatabase(context).gameStateDao()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(GameState::class.java)

    suspend fun loadGame(): GameState {
        return try {
            val entity = dao.getGameState()
            if (entity != null) {
                adapter.fromJson(entity.stateJson) ?: createInitialState()
            } else {
                createInitialState()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            createInitialState()
        }
    }

    suspend fun saveGame(state: GameState) {
        try {
            val json = adapter.toJson(state)
            dao.saveGameState(GameStateEntity(stateJson = json))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun createInitialState(): GameState {
        // Generate preloaded parts / catalog
        val initialParts = generatePreloadedComponents()
        val initialRivals = listOf(
            RivalCompany("MegaCorp", "МC", 250000, 30.0, 4.8, "Billboard Blitz"),
            RivalCompany("FruitEngine", "FE", 500000, 40.0, 4.9, "Premium Socials"),
            RivalCompany("PearCorp", "PC", 85000, 15.0, 4.3, "None"),
            RivalCompany("NanoLink", "NL", 35000, 5.0, 3.8, "Street Banners")
        )
        val initialLeaders = listOf(
            LeaderboardPlayer("1", 1, "FruitEngine CEO", 500000, "FruitEngine"),
            LeaderboardPlayer("2", 2, "MegaCorp Inc.", 250000, "MegaCorp"),
            LeaderboardPlayer("3", 3, "PearCorp Ltd.", 85000, "PearCorp"),
            LeaderboardPlayer("4", 4, "NanoLink Labs", 35000, "NanoLink"),
            LeaderboardPlayer("user", 5, "Игрок (Вы)", 15000, "Silicon Empire", isUser = true)
        )

        val employees = listOf(
            StaffMember("emp_1", "Сергей Assembler", StaffRole.ASSEMBLER, 2, 80, 100, 5, "Idle"),
            StaffMember("emp_2", "Елена Marketer", StaffRole.MARKETER, 3, 120, 100, 4, "Idle")
        )

        return GameState(
            cash = 15000,
            inventory = initialParts.shuffled().take(12), // Give starting inventory of 12 components
            rivalFirms = initialRivals,
            topLeaderboard = initialLeaders,
            employees = employees
        )
    }

    fun generatePreloadedComponents(): List<GameComponent> {
        val list = mutableListOf<GameComponent>()
        // PC Parts: CASES
        list.add(GameComponent("case_atx_entry", ComponentType.CASE, "Офисный Кейс V1", "Generic", 40, 50, 10, 0, 0, "ATX", "Стандартный черный корпус для ПК", ComponentTier.ENTRY))
        list.add(GameComponent("case_gaming_mid", ComponentType.CASE, "Neon Flow Mid-Tower", "CoolerMasterX", 120, 150, 40, 15, -5, "ATX", "Стильный корпус с RGB-подсветкой и отличным продувом", ComponentTier.MID))
        list.add(GameComponent("case_glass_high", ComponentType.CASE, "Cosmo Glass Prism", "Lian-L", 280, 350, 80, 25, -10, "ATX", "Корпус из закаленного стекла с разделенными зонами", ComponentTier.HIGH))

        // PC Parts: MOTHERBOARDS
        list.add(GameComponent("mb_h610_entry", ComponentType.MOTHERBOARD, "H610 Desktop Classic", "Asub", 70, 90, 15, 45, 2, "Intel LGA1700", "Материнская плата начального уровня", ComponentTier.ENTRY))
        list.add(GameComponent("mb_b760_mid", ComponentType.MOTHERBOARD, "B760 Gaming Elite", "MZZI", 140, 180, 45, 65, -3, "Intel LGA1700", "Сбалансированная плата с радиаторами для разгона", ComponentTier.MID))
        list.add(GameComponent("mb_x670_high", ComponentType.MOTHERBOARD, "X670 Carbon Creator", "Gigapower", 320, 400, 85, 95, -8, "AMD AM5", "Топовая плата с поддержкой экстремального питания", ComponentTier.HIGH))

        // PC Parts: CPU
        list.add(GameComponent("cpu_i3_entry", ComponentType.CPU, "Int-Core i3-12100", "Inter-Core", 90, 120, 25, 60, 55, "Intel LGA1700", "4-ядерный офисный процессор", ComponentTier.ENTRY))
        list.add(GameComponent("cpu_r5_mid", ComponentType.CPU, "A-M-D Ryzen 5 7600X", "A-M-D", 180, 230, 55, 105, 80, "AMD AM5", "Популярный 6-ядерный игровой процессор со свободным множителем", ComponentTier.MID))
        list.add(GameComponent("cpu_i9_ultra", ComponentType.CPU, "Int-Core i9-14900KS", "Inter-Core", 550, 680, 98, 253, 98, "Intel LGA1700", "24-ядерный монстр производительности. Требует водяного охлаждения!", ComponentTier.ULTRA))

        // PC Parts: GPU
        list.add(GameComponent("gpu_gt1030_entry", ComponentType.GPU, "GeForce GT 1030 Silent", "Nvidia-X", 60, 80, 12, 30, 45, "PCIe4", "Пассивное охлаждение, отлично для офиса", ComponentTier.ENTRY))
        list.add(GameComponent("gpu_rtx4060_mid", ComponentType.GPU, "GeForce RTX 4060 Storm", "Nvidia-X", 320, 399, 58, 115, 68, "PCIe5", "Превосходная видеокарта среднего уровня, трассировка лучей", ComponentTier.MID))
        list.add(GameComponent("gpu_rtx4090_ultra", ComponentType.GPU, "GeForce RTX 4090 Colossus 24GB", "Nvidia-X", 1600, 1999, 100, 450, 85, "PCIe5", "Ультимативная видеокарта, рендеринг и игры в 4K", ComponentTier.ULTRA))

        // PC Parts: COOLING
        list.add(GameComponent("cool_stock_entry", ComponentType.COOLING, "Stock Box Cooler", "Generic", 10, 15, 10, 5, -55, "Universal", "Обычный кулер из коробки, шумный", ComponentTier.ENTRY))
        list.add(GameComponent("cool_tower_mid", ComponentType.COOLING, "Dark Rock Custom CPU Stack", "Be-Quiet", 50, 65, 45, 12, -90, "Universal", "Башенный кулер со 120мм вентилятором, тихий", ComponentTier.MID))
        list.add(GameComponent("cool_water_high", ComponentType.COOLING, "Kraken Trinity 360 AIO", "NZX-T", 180, 230, 85, 25, -135, "Universal", "Трехсекционное водяное охлаждение с LCD экраном", ComponentTier.HIGH))

        // PC Parts: PSU
        list.add(GameComponent("psu_450_entry", ComponentType.PSU, "PowerBox 450W Lite", "Generic", 25, 35, 10, 450, 45, "ATX", "Базовый блок питания, сертификат 80+", ComponentTier.ENTRY))
        list.add(GameComponent("psu_750_mid", ComponentType.PSU, "Pure Power 750W", "Be-Quiet", 80, 110, 50, 750, 25, "ATX", "Золотой стандарт, модульные кабели, японские конденсаторы", ComponentTier.MID))
        list.add(GameComponent("psu_1200_ultra", ComponentType.PSU, "PowerCore Titan 1200W", "Gigapower", 240, 300, 95, 1200, 12, "ATX", "Платиновый киловаттник для экстремальных конфигураций", ComponentTier.ULTRA))

        // SHARED PARTS: RAM
        list.add(GameComponent("ram_8gb_entry", ComponentType.RAM, "ValueMem 8GB DDR4 3200", "Sams-Pung", 20, 30, 15, 4, 32, "DIMM/DDR4", "Одиночный модуль бюджетной оперативной памяти", ComponentTier.ENTRY))
        list.add(GameComponent("ram_16gb_mid", ComponentType.RAM, "Viper RGB 16GB (2x8) DDR5 6000", "Fury", 60, 80, 55, 8, 40, "DIMM/DDR5", "Комплект двухканальной игровой памяти высокой частоты", ComponentTier.MID))
        list.add(GameComponent("ram_64gb_ultra", ComponentType.RAM, "Dominator Extreme 64GB (2x32) DDR5 7200", "CorsairX", 220, 280, 95, 12, 50, "DIMM/DDR5", "Премиум модули памяти с тонким разгоном таймингов", ComponentTier.ULTRA))

        // SHARED PARTS: STORAGE
        list.add(GameComponent("storage_1tb_hdd", ComponentType.STORAGE, "Barracuda 1TB SATA HDD", "TechGate", 30, 45, 10, 6, 28, "SATA", "Медленный, но вместительный жесткий диск", ComponentTier.ENTRY))
        list.add(GameComponent("storage_1tb_nvme", ComponentType.STORAGE, "SuperDrive 1TB M.2 NVMe PCIe4", "Sams-Pung", 70, 95, 60, 5, 42, "M.2", "Быстрый твердотельный накопитель, скорость до 5000 МБ/с", ComponentTier.MID))
        list.add(GameComponent("storage_2tb_ultra", ComponentType.STORAGE, "Titanium M.2 NVMe PCIe5 2TB", "Sams-Pung", 190, 240, 98, 8, 48, "M.2", "Флагманский PCIe Gen5 SSD, эксклюзивная скорость до 14000 МБ/с", ComponentTier.ULTRA))

        // PHONES SPECIFIC: FRAMES
        list.add(GameComponent("phone_frame_plastic", ComponentType.FRAME, "Пластиковый корпус Phone Mini", "Generic", 15, 25, 10, 0, 0, "Compact", "Легкий бюджетный пластиковый корпус смартфона", ComponentTier.ENTRY))
        list.add(GameComponent("phone_frame_retro", ComponentType.FRAME, "Металлическая рамка AirWave Flex", "Alu-Force", 35, 50, 45, 0, 0, "Compact", "Алюминиевый корпус с хорошей теплоотдачей", ComponentTier.MID))
        list.add(GameComponent("phone_frame_titanium", ComponentType.FRAME, "Титановый сплав Chronos Armor", "Alu-Force", 120, 160, 90, 0, 0, "Compact", "Экстремально прочная титановая рама, премиум-тактильность", ComponentTier.HIGH))

        // PHONES SPECIFIC: SOC
        list.add(GameComponent("phone_soc_helio", ComponentType.SOC, "Helio Basic G35 Octa", "Media-Chip", 25, 40, 15, 4, 38, "BGA", "Базовый 8-ядерный чипсет для мессенджеров и звонков", ComponentTier.ENTRY))
        list.add(GameComponent("phone_soc_d9000", ComponentType.SOC, "Dimens-TX 9000 Pro", "Media-Chip", 110, 150, 60, 7, 52, "BGA", "Мощный мобильный процессор с графикой 10-ядер", ComponentTier.MID))
        list.add(GameComponent("phone_soc_bionic", ComponentType.SOC, "A18 Cyber Bionic Max", "FruitEngine", 300, 380, 96, 12, 65, "BGA", "Лидирующий мобильный чип с нейромодулем ИИ", ComponentTier.ULTRA))

        // PHONES SPECIFIC: SCREENS
        list.add(GameComponent("phone_screen_lcd", ComponentType.SCREEN, "HD+ IPS 60Hz Panel", "Sams-Pung", 20, 30, 15, 2, 0, "MIPI", "Базовый IPS экран с хорошей цветопередачей", ComponentTier.ENTRY))
        list.add(GameComponent("phone_screen_amoled", ComponentType.SCREEN, "FHD+ Super AMOLED 120Hz", "Sams-Pung", 80, 110, 65, 4, 0, "MIPI", "Плавная матрица с глубоким черным цветом и HDR10", ComponentTier.MID))
        list.add(GameComponent("phone_screen_retina", ComponentType.SCREEN, "Ultra Retina OLED Pro-Motion 144Hz", "FruitEngine", 220, 290, 95, 6, 0, "MIPI", "Идеальная калибровка, пиковая яркость 2500 нит", ComponentTier.HIGH))

        // PHONES SPECIFIC: CAMERAS
        list.add(GameComponent("phone_cam_12m", ComponentType.CAMERA, "12MP Single Cam Module", "Sony-Sensor", 15, 25, 12, 1, 0, "Standard-Flex", "Базовая камера для фиксации документов", ComponentTier.ENTRY))
        list.add(GameComponent("phone_cam_64m_mid", ComponentType.CAMERA, "64MP Quad-Sensor Matrix", "Sony-Sensor", 55, 75, 55, 3, 0, "Standard-Flex", "Оптическая стабилизация, хорошая съемка ночью", ComponentTier.MID))
        list.add(GameComponent("phone_cam_200m_high", ComponentType.CAMERA, "200MP Leica Cinematic Lens", "Leic-X", 180, 240, 95, 5, 0, "Standard-Flex", "Профессиональный сенсор, 5x оптический зум, 8K видео", ComponentTier.HIGH))

        // PHONES SPECIFIC: BATTERIES (shared by Laptops, Consoles with custom voltages)
        list.add(GameComponent("phone_bat_3000", ComponentType.BATTERY, "Li-Po 3000 mAh Standard", "Generic", 10, 15, 12, 10, 42, "Power-Pin", "Емкость на день обычного использования", ComponentTier.ENTRY))
        list.add(GameComponent("phone_bat_5000", ComponentType.BATTERY, "Li-On 5000 mAh FastCharge", "Sams-Pung", 25, 35, 55, 25, 50, "Power-Pin", "Поддержка быстрой зарядки до 67 Вт", ComponentTier.MID))
        list.add(GameComponent("phone_bat_7000", ComponentType.BATTERY, "Graphene Hybrid 7000 mAh Super", "Sams-Pung", 80, 110, 92, 120, 38, "Power-Pin", "Экстремально долговечный графеновый элемент, холоднее обычного", ComponentTier.HIGH))

        // LAPTOPS SPECIFIC: LAPTOP_CHASSIS
        list.add(GameComponent("lap_chassis_plastic", ComponentType.LAPTOP_CHASSIS, "Chassis Lite 15.6 Polycarbonate", "Generic", 50, 75, 15, 0, 0, "Laptop", "Простой пластиковый каркас ноутбука", ComponentTier.ENTRY))
        list.add(GameComponent("lap_chassis_slim", ComponentType.LAPTOP_CHASSIS, "AirSlim-14 Aluminum Chassis", "Alu-Force", 130, 180, 60, 0, 0, "Laptop", "Тонкий металлический каркас класса Ультрабук", ComponentTier.MID))
        list.add(GameComponent("lap_chassis_carbon", ComponentType.LAPTOP_CHASSIS, "Carbon Fiber X-Shield Pro 17", "Alu-Force", 300, 380, 95, 0, 0, "Laptop", "Прочный углепластик с интегрированным охлаждением клавиатуры", ComponentTier.ULTRA))

        // LAPTOPS SPECIFIC: MOBILE_CPU
        list.add(GameComponent("lap_cpu_ryzen3", ComponentType.MOBILE_CPU, "Core Ryzen 3 Mobile 5300U", "A-M-D", 75, 100, 20, 15, 48, "Laptop-BGA", "Энергоэффективный чип для офисной работы", ComponentTier.ENTRY))
        list.add(GameComponent("lap_cpu_corei5", ComponentType.MOBILE_CPU, "Int-Core i5-13500H Pro", "Inter-Core", 160, 210, 58, 45, 74, "Laptop-BGA", "Отличный мобильный процессор для игр и дизайна", ComponentTier.MID))
        list.add(GameComponent("lap_cpu_ryzen9", ComponentType.MOBILE_CPU, "Ryzen 9 Mobile 8945HS", "A-M-D", 380, 470, 94, 54, 82, "Laptop-BGA", "Мощнейший 8-ядерный процессор нового поколения со встроенным NPU ИИ", ComponentTier.ULTRA))

        // LAPTOPS SPECIFIC: MOBILE_GPU
        list.add(GameComponent("lap_gpu_rtx4050m", ComponentType.MOBILE_GPU, "RTX 4050 Mobile Edition", "Nvidia-X", 180, 240, 48, 60, 72, "MXM", "Дискретная мобильная видеокарта для игр на средних", ComponentTier.MID))
        list.add(GameComponent("lap_gpu_rtx4080m", ComponentType.MOBILE_GPU, "RTX 4080 Mobile Extreme 12GB", "Nvidia-X", 550, 690, 88, 150, 88, "MXM", "Топовый графический чип для тяжелых 3D игр дома", ComponentTier.HIGH))

        // CONSOLE SPECIFIC: CONSOLE_SHELL
        list.add(GameComponent("con_shell_cubic", ComponentType.CONSOLE_SHELL, "CubeShell Compact Console Case", "Generic", 35, 50, 20, 0, 0, "Console", "Компактный квадратный корпус консоли", ComponentTier.ENTRY))
        list.add(GameComponent("con_shell_neon", ComponentType.CONSOLE_SHELL, "NeoBox Arc Vertical Tower", "Lian-L", 90, 120, 60, 0, 0, "Console", "Эффектный вертикальный корпус с вентиляционными ребрами", ComponentTier.MID))

        // CONSOLE SPECIFIC: UNIFIED_BOARD
        list.add(GameComponent("con_board_unified", ComponentType.UNIFIED_BOARD, "Console Arch board Rev C", "Asub", 80, 110, 50, 35, 10, "CustomConsole", "Плата с объединенной шиной сверхнизкой задержки", ComponentTier.MID))

        // CONSOLE SPECIFIC: CONSOLE_SOC
        list.add(GameComponent("con_soc_apulite", ComponentType.CONSOLE_SOC, "A-M-D APU Jaguar Core Custom", "A-M-D", 100, 130, 28, 90, 65, "Console-Soc", "Оптимизированный APU для бюджетных приставок", ComponentTier.ENTRY))
        list.add(GameComponent("con_soc_apuextreme", ComponentType.CONSOLE_SOC, "Zen4 Custom RDNA3 Super-SOC", "A-M-D", 280, 360, 88, 180, 82, "Console-Soc", "Передовой гибридный чип с производительностью PS5/Xbox Series X", ComponentTier.ULTRA))

        // CONSOLE SPECIFIC: THERMAL_UNIT
        list.add(GameComponent("con_therm_vapour", ComponentType.THERMAL_UNIT, "Vapor Chamber Active Console Vent", "Be-Quiet", 40, 55, 60, 15, -85, "ConsoleCool", "Испарительная камера со сверхтихой турбиной", ComponentTier.MID))

        return list
    }
}
