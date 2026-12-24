package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Database(
    entities = [
        MenuItemEntity::class,
        CartItemEntity::class,
        OrderEntity::class,
        OrderMessageEntity::class,
        KitchenMessageEntity::class,
        DriverEntity::class,
        AppSettingsEntity::class,
        StaffAccessRequestEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class DreamCityDatabase : RoomDatabase() {
    abstract fun menuDao(): MenuDao
    abstract fun cartDao(): CartDao
    abstract fun orderDao(): OrderDao
    abstract fun orderMessageDao(): OrderMessageDao
    abstract fun kitchenMessageDao(): KitchenMessageDao
    abstract fun driverDao(): DriverDao
    abstract fun settingsDao(): SettingsDao
    abstract fun staffAccessDao(): StaffAccessDao

    suspend fun ensureSeeded(context: Context) = withContext(Dispatchers.IO) {
        val assetItems = loadMenuFromAssets(context)
        if (menuDao().count() == 0) {
            if (assetItems.isNotEmpty()) {
                menuDao().insertAll(assetItems)
            }
        } else if (assetItems.isNotEmpty()) {
            val existingNames = menuDao().getAllNames().toHashSet()
            val missingYemeni = assetItems.filter {
                it.category == "أكلات يمنية أصيلة" && it.name !in existingNames
            }
            if (missingYemeni.isNotEmpty()) {
                menuDao().insertAll(missingYemeni)
            }
        }
        if (driverDao().count() == 0) {
            driverDao().insert(DriverEntity(name = "السائق 1", pin = "1111", phone = ""))
        }

        val defaultOffers = JSONArray().apply {
            put(JSONObject().put("title", "وليمة العائلة اليمنية").put("text", "مندي لحم + دجاج شواية + ملوح + سحاوق + عصير عائلي تكفي 5 أشخاص"))
            put(JSONObject().put("title", "عرض الصحن المشكل").put("text", "نفر مندي + نفر زربيان عدني + سلطة دريم + مشروب عائلي بسعر خاص"))
            put(JSONObject().put("title", "عرض المظبي والشواء").put("text", "حبة دجاج فحم + ملوح ساخن + ثوم + بطاطس + مشروبين باردين"))
            put(JSONObject().put("title", "باقة الحلى والقهوة").put("text", "بنت الصحن أو عريكة ملكية + دلة شاي عدني أو قهوة قشر بالزنجبيل"))
            put(JSONObject().put("title", "توصيل مجاني").put("text", "توصيل مجاني داخل المدينة للطلبات فوق 10,000 ريال"))
            put(JSONObject().put("title", "عرض السفرة السريعة").put("text", "طبق شاورما عربي + برجر + بطاطس مقرمشة + عصير كوكتيل دريم"))
            put(JSONObject().put("title", "متابعة لحظية للطلب").put("text", "اطلب مباشرة وتابع السائق على الخريطة مع تواصل فوري"))
        }.toString()

        val defaultTimeOffers = JSONArray().apply {
            put(JSONObject().put("from", 6).put("to", 11).put("title", "فطور الصباح اليمني").put("text", "فول ومقلقل كبدة وفاصوليا ومطبق وشاي عدني طازج"))
            put(JSONObject().put("from", 11).put("to", 16).put("title", "عروض الغداء الفاخرة").put("text", "مندي لحم وحنيذ وزربيان عدني وسلتة وفحسة ساخنة يومياً"))
            put(JSONObject().put("from", 16).put("to", 19).put("title", "عصرية دريم").put("text", "بنت الصحن بالعسل وعريكة ملكية مع قهوة القشر اليمنية"))
            put(JSONObject().put("from", 19).put("to", 24).put("title", "سهرة المشويات والعشاء").put("text", "مشاوي فحم ومظبي وبروست ومطبق مع عصير عرائسي"))
            put(JSONObject().put("from", 0).put("to", 6).put("title", "طلبات آخر الليل").put("text", "شاورما وبرجر وسندوتشات ساخنة وعصائر طازجة"))
        }.toString()

        val existingSettings = settingsDao().getSettings()
        if (existingSettings == null) {
            settingsDao().upsert(
                AppSettingsEntity(
                    id = 1,
                    restaurantName = "مطاعم دريم سيتي",
                    tagline = "طعم أصيل .. جودة عالية",
                    themeMode = "night",
                    whatsappNumber = "",
                    deliveryOnly = false,
                    storeLat = 15.3694,
                    storeLng = 44.1910,
                    cashierPin = "2468",
                    adminPin = "1234",
                    offersJson = defaultOffers,
                    timeOffersJson = defaultTimeOffers
                )
            )
        } else {
            val currentOffersCount = runCatching { JSONArray(existingSettings.offersJson).length() }.getOrDefault(0)
            val currentTimeOffersCount = runCatching { JSONArray(existingSettings.timeOffersJson).length() }.getOrDefault(0)
            if (currentOffersCount <= 2 || currentTimeOffersCount <= 4) {
                settingsDao().upsert(
                    existingSettings.copy(
                        offersJson = if (currentOffersCount <= 2) defaultOffers else existingSettings.offersJson,
                        timeOffersJson = if (currentTimeOffersCount <= 4) defaultTimeOffers else existingSettings.timeOffersJson
                    )
                )
            }
        }
    }

    private fun loadMenuFromAssets(context: Context): List<MenuItemEntity> {
        val raw = runCatching {
            context.assets.open("menu_data.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrElse { return emptyList() }

        val popularNames = setOf(
            "طبق كوكتيل مشاوي دريم",
            "نفر أرز مندي",
            "حبة دجاج برياني مع الأرز",
            "حبه بروست دجاج",
            "طبق شاورما عربي",
            "بيتزا الفصول الأربعة",
            "عصير كوكتيل دريم",
            "عصير عرائسي",
            "نفر سلته",
            "نفر فحسة",
            "كنافة أقماع بالنوتيلا",
            "قطعة تشيز كيك لوتس",
            "نفر معصوب",
            "نفر سلطة دريم"
        )

        val arr = JSONArray(raw)
        val out = ArrayList<MenuItemEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isEmpty()) continue
            val price = obj.optInt("price", 0)
            val cat = obj.optString("cat", "أخرى").trim().ifEmpty { "أخرى" }
            val desc = obj.optString("desc", "").trim()
            val tagsArr = obj.optJSONArray("tags")
            val tagsList = mutableListOf<String>()
            if (tagsArr != null) {
                for (t in 0 until tagsArr.length()) {
                    val tg = tagsArr.optString(t).trim()
                    if (tg.isNotEmpty()) tagsList.add(tg)
                }
            }
            val isPop = name in popularNames || "مميز" in tagsList
            if (isPop && "مميز" !in tagsList) tagsList.add("مميز")
            if (name.contains("عائل") || name.contains("كوكتيل مشاوي") || name.contains("ربع ذبيحة") || name.contains("طبق بحري")) {
                if ("عائلة" !in tagsList) tagsList.add("عائلة")
            }
            if (name.contains("سحاوق") || name.contains("فحسة") || name.contains("سلته") || name.contains("زنجر")) {
                if ("حار" !in tagsList) tagsList.add("حار")
            }
            if (cat == "سلطات" || name.contains("حُمص") || name.contains("تبولة") || name.contains("متبل") || name.contains("خضار")) {
                if ("نباتي" !in tagsList) tagsList.add("نباتي")
            }
            if (name.contains("أيسكريم") || name.contains("شيبس") || name.contains("مارجيتا") || name.contains("برجر")) {
                if ("أطفال" !in tagsList) tagsList.add("أطفال")
            }

            out.add(
                MenuItemEntity(
                    name = name,
                    price = price,
                    category = cat,
                    description = desc,
                    tagsCsv = tagsList.joinToString(","),
                    isPopular = isPop
                )
            )
        }
        return out
    }

    companion object {
        @Volatile
        private var INSTANCE: DreamCityDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu_items ADD COLUMN imageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE menu_items ADD COLUMN isAvailable INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN recoveryEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN resetCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN resetCodeExpiresAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN defaultDeliveryFee INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN soundAlertsEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN customerAppEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN customerClosedMessage TEXT NOT NULL DEFAULT 'المطعم مغلق مؤقتاً، نعود لخدمتكم قريباً'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN staffAppEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN deliveryEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS staff_access_requests (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        staffName TEXT NOT NULL,
                        role TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        status TEXT NOT NULL,
                        assignedPin TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE order_messages ADD COLUMN senderName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE kitchen_messages ADD COLUMN repliedBy TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): DreamCityDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DreamCityDatabase::class.java,
                    "dream_city_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { INSTANCE = it }
            }
        }
    }
}
