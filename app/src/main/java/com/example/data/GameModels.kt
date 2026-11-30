package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CareerProfile(
    val userId: String = "",
    val driverName: String = "Kamal Perera",
    val moneyLkr: Long = 2500L,
    val totalEarningsLkr: Long = 2500L,
    val dailyEarningsLkr: Long = 0L,
    val reputation: Long = 100L,
    val completedRides: Long = 0L,
    val distanceKm: Double = 0.0,
    val activeVehicleId: String = "classic_bajaj",
    val ownedVehicleIds: List<String> = listOf("classic_bajaj"),
    val paintColorHex: String = "#D92B2B",
    val engineLevel: Long = 1L,
    val tankLevel: Long = 1L,
    val suspensionLevel: Long = 1L,
    val brakeLevel: Long = 1L,
    val wheelStyle: String = "classic_steel",
    val interiorTheme: String = "quilted_tan",
    val exteriorDecal: String = "none",
    val fuelPercent: Double = 100.0,
    val vehicleHealth: Double = 100.0,
    val voiceEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val language: String = "EN",
    val weatherMode: String = "DYNAMIC",
    val graphicsQuality: String = "HIGH",
    val lastX: Double = -63.0,
    val lastZ: Double = -45.0,
    val lastHeading: Double = 0.0,
    val timeHours: Double = 10.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TripLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pickupZone: String = "",
    val dropoffZone: String = "",
    val passengerName: String = "",
    val distanceMeters: Long = 0L,
    val fareLkr: Long = 0L,
    val rating: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class AppLanguage(val code: String, val labelEn: String, val labelSi: String) {
    EN("EN", "English", "ඉංග්‍රීසි (English)"),
    SI("SI", "සිංහල", "සිංහල (Sinhala)");

    companion object {
        fun fromRaw(raw: String): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class WeatherMode(val label: String, val labelSi: String) {
    DYNAMIC("Dynamic Cycle", "ස්වයංක්‍රීය කාලගුණය"),
    SUNNY("Tropical Sun", "හිරු එළිය"),
    RAIN("Monsoon Rain", "මෝසම් වැස්ස"),
    CLOUDY("Cloudy Sky", "වලාකුළු"),
    FOG("Morning Fog", "උදෑසන මීදුම"),
    MIST("Hill Mist", "කඳුකර මීදුම"),
    NIGHT("Island Night", "රාත්‍රිය");

    companion object {
        fun fromRaw(raw: String): WeatherMode =
            entries.firstOrNull { it.name == raw } ?: DYNAMIC
    }
}

enum class GraphicsQuality(val label: String, val labelSi: String) {
    HIGH("High Detail", "ඉහළ ගුණාත්මක"),
    BALANCED("4GB RAM Optimized", "4GB RAM සඳහා සුදුසු");

    companion object {
        fun fromRaw(raw: String): GraphicsQuality =
            entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

data class TukTukSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val priceLkr: Long,
    val baseMaxSpeedKmh: Float,
    val baseAccel: Float,
    val handling: Float,
    val fuelEfficiency: Float,
    val defaultHex: String
)

data class PaintOption(
    val name: String,
    val hex: String,
    val priceLkr: Long
)

data class CustomizationOption(
    val id: String,
    val name: String,
    val sinhalaName: String,
    val priceLkr: Long,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float
)

enum class LandmarkType {
    TRANSPORT, MARKET, BEACH, HOSPITAL, SCHOOL, PETROL, RESIDENTIAL, RESTAURANT, TEMPLE, WATERFALL
}

data class ColomboLandmark(
    val id: String,
    val name: String,
    val sinhalaName: String,
    val district: String,
    val x: Float,
    val z: Float,
    val type: LandmarkType,
    val description: String,
    val province: Province = Province.WESTERN
)

data class MissionContract(
    val id: String,
    val title: String,
    val passengerName: String,
    val passengerRole: String,
    val isFemale: Boolean,
    val pickupLandmarkId: String,
    val dropoffLandmarkId: String,
    val bonusLkr: Long,
    val requestSinhala: String,
    val requestSinglish: String,
    val requestEnglish: String,
    val requiredReputation: Long = 0L
)

object ColomboWorldData {
    val tukTukCatalog = listOf(
        TukTukSpec(
            id = "classic_bajaj",
            name = "Bajaj 2-Stroke Classic",
            subtitle = "Iconic Colombo street runner with classic putt-putt rumble",
            priceLkr = 0L,
            baseMaxSpeedKmh = 68f,
            baseAccel = 12.5f,
            handling = 1.0f,
            fuelEfficiency = 1.0f,
            defaultHex = "#D92B2B"
        ),
        TukTukSpec(
            id = "re_4s_deluxe",
            name = "RE 4S Metered Taxi",
            subtitle = "Smooth 4-stroke engine, reinforced suspension & digital meter",
            priceLkr = 4500L,
            baseMaxSpeedKmh = 78f,
            baseAccel = 14.5f,
            handling = 1.12f,
            fuelEfficiency = 1.25f,
            defaultHex = "#F4A21D"
        ),
        TukTukSpec(
            id = "colombo_etuk",
            name = "Ceylon E-Tuk Eco",
            subtitle = "Zero-emission electric drivetrain with rapid city & hill torque",
            priceLkr = 8500L,
            baseMaxSpeedKmh = 84f,
            baseAccel = 17.0f,
            handling = 1.2f,
            fuelEfficiency = 1.6f,
            defaultHex = "#2D936C"
        ),
        TukTukSpec(
            id = "vip_sport",
            name = "Mathra Turbo GT",
            subtitle = "Custom-tuned island express with turbo boost & alloy rims",
            priceLkr = 15000L,
            baseMaxSpeedKmh = 102f,
            baseAccel = 20.0f,
            handling = 1.32f,
            fuelEfficiency = 1.15f,
            defaultHex = "#118AB2"
        )
    )

    val paintOptions = listOf(
        PaintOption("Colombo Crimson", "#D92B2B", 0L),
        PaintOption("Saffron Gold", "#F4A21D", 450L),
        PaintOption("Kelani Emerald", "#2D936C", 450L),
        PaintOption("Galle Ocean Blue", "#118AB2", 600L),
        PaintOption("Kandy Sunset", "#EA580C", 650L),
        PaintOption("Midnight Onyx", "#1F2937", 900L)
    )

    val wheelStyles = listOf(
        CustomizationOption("classic_steel", "Classic Steel Rim", "සාමාන්‍ය රෝද", 0L, 0.72f, 0.74f, 0.78f),
        CustomizationOption("alloy_gold", "Saffron Alloy", "රන්වන් ඇලෝයි", 750L, 0.94f, 0.72f, 0.18f),
        CustomizationOption("sport_black", "Matte Sport Alloy", "ස්පෝර්ට් කළු", 950L, 0.22f, 0.24f, 0.28f),
        CustomizationOption("chrome_ceylon", "Chrome Dish", "ක්‍රෝම් රෝද", 1200L, 0.92f, 0.94f, 0.98f)
    )

    val interiorThemes = listOf(
        CustomizationOption("quilted_tan", "Quilted Tan", "දුඹුරු ආසන", 0L, 0.28f, 0.18f, 0.12f),
        CustomizationOption("crimson_velvet", "Crimson Velvet", "රතු වෙල්වට්", 650L, 0.62f, 0.14f, 0.16f),
        CustomizationOption("ocean_vinyl", "Galle Teal", "නිල් වයිනයිල්", 750L, 0.12f, 0.45f, 0.56f),
        CustomizationOption("vip_leather", "VIP Cream Leather", "VIP සුදු හම්", 1100L, 0.78f, 0.72f, 0.58f)
    )

    val exteriorDecals = listOf(
        CustomizationOption("none", "Clean Paint", "සරල වර්ණය", 0L, 1.0f, 1.0f, 1.0f),
        CustomizationOption("lotus_stripe", "Lotus Racing Stripe", "නෙළුම් ඉර", 500L, 0.96f, 0.78f, 0.18f),
        CustomizationOption("lion_gold", "Ceylon Gold Trim", "සිංහ රන් ඉරි", 800L, 0.98f, 0.68f, 0.12f),
        CustomizationOption("colombo_taxi", "Metered Taxi Checker", "ටැක්සි ඉරි", 650L, 0.16f, 0.18f, 0.20f),
        CustomizationOption("island_wave", "Ocean Wave", "මුහුදු රැල්ල", 900L, 0.14f, 0.68f, 0.84f)
    )

    // Connected Colombo city landmarks + key regional Sri Lanka landmark destinations
    val landmarks: List<ColomboLandmark> = listOf(
        ColomboLandmark("fort_station", "Fort Railway Station", "කොටුව දුම්රිය ස්ථානය", "Colombo Fort", -63f, -63f, LandmarkType.TRANSPORT, "Busy red-brick colonial rail hub with commuters & bus stands.", Province.WESTERN),
        ColomboLandmark("pettah_market", "Pettah Floating Market", "පිටකොටුව වෙළඳපොළ", "Pettah", 21f, -63f, LandmarkType.MARKET, "Vibrant bazaar alleys packed with spice stalls & shopkeepers.", Province.WESTERN),
        ColomboLandmark("galle_face", "Galle Face Green", "ගාලු මුවදොර පිටිය", "Galle Face", -105f, 21f, LandmarkType.BEACH, "Scenic oceanfront promenade along the Indian Ocean.", Province.WESTERN),
        ColomboLandmark("ceypetco_petrol", "Ceypetco Petrol Shed", "ඉන්ධන පිරවුම්හල", "Maradana", 63f, -21f, LandmarkType.PETROL, "Drive through the forecourt to refuel your tuk tuk!", Province.WESTERN),
        ColomboLandmark("national_hospital", "Colombo National Hospital", "ජාතික රෝහල", "Town Hall", 21f, 21f, LandmarkType.HOSPITAL, "Main city medical center with emergency lane & pickup bay.", Province.WESTERN),
        ColomboLandmark("royal_school", "Colombo Central College", "මධ්‍ය මහා විද්‍යාලය", "Cinnamon Gardens", 63f, 63f, LandmarkType.SCHOOL, "Historic school campus with students in crisp white uniforms.", Province.WESTERN),
        ColomboLandmark("kottu_corner", "Bambalapitiya Kottu Kade", "කොත්තු කඩේ", "Bambalapitiya", -21f, 63f, LandmarkType.RESTAURANT, "Famous Sri Lankan street food & tea shop corner.", Province.WESTERN),
        ColomboLandmark("kelani_village", "Weluwana Village", "වැලුවන ගම", "Outer Colombo", 105f, 105f, LandmarkType.RESIDENTIAL, "Quiet leafy residential neighborhood with tiled-roof homes.", Province.WESTERN),
        // Island-wide highlight landmarks (backed by 54-town SriLankaGeography)
        ColomboLandmark("town_negombo", "Negombo Lagoon Beach", "මීගමුව වෙරළ", "Negombo", -108f, -280f, LandmarkType.BEACH, "Western lagoon harbor and sandy tourist promenade.", Province.WESTERN),
        ColomboLandmark("town_kandy", "Kandy Temple Square", "මහනුවර දළදා මාලිගාව", "Kandy", 195f, -175f, LandmarkType.TEMPLE, "Sacred lakeside hill capital in the Central Province.", Province.CENTRAL),
        ColomboLandmark("town_nuwara_eliya", "Nuwara Eliya Tea Hills", "නුවරඑළිය තේ වතු", "Nuwara Eliya", 250f, -20f, LandmarkType.WATERFALL, "Highland tea estates wrapped in cool mountain mist.", Province.CENTRAL),
        ColomboLandmark("town_galle", "Galle Dutch Fort", "ගාල්ල කොටුව", "Galle", -8f, 442f, LandmarkType.BEACH, "Historic southern ramparts, lighthouse & ocean bay.", Province.SOUTHERN),
        ColomboLandmark("town_matara", "Matara Coastal Bus Hub", "මාතර නගරය", "Matara", 120f, 496f, LandmarkType.TRANSPORT, "Southern coastal city overlooking Dondra & Paravi Duwa.", Province.SOUTHERN),
        ColomboLandmark("town_ella", "Ella Gap & Nine Arch", "ඇල්ල කපොල්ල", "Ella", 345f, 110f, LandmarkType.WATERFALL, "Dramatic Uva mountain ridge, waterfalls & misty train viaduct.", Province.UVA),
        ColomboLandmark("town_anuradhapura", "Anuradhapura Sacred City", "අනුරාධපුර පූජා නගරය", "Anuradhapura", 125f, -515f, LandmarkType.TEMPLE, "Ancient white dagobas & tranquil reservoir bunds.", Province.NORTH_CENTRAL),
        ColomboLandmark("town_trincomalee", "Trincomalee Harbor", "ත්‍රිකුණාමලය වරාය", "Trincomalee", 385f, -590f, LandmarkType.BEACH, "Turquoise eastern bay & Koneswaram cliff sanctuary.", Province.EASTERN),
        ColomboLandmark("town_arugam_bay", "Arugam Bay Surf Point", "ආරුගම් බොක්ක", "Arugam Bay", 550f, 220f, LandmarkType.BEACH, "Sunrise surf cove on the Eastern Province coastline.", Province.EASTERN),
        ColomboLandmark("town_jaffna", "Jaffna Fort & Nallur", "යාපනය කොටුව", "Jaffna", 24f, -1075f, LandmarkType.TEMPLE, "Northern peninsula capital framed by palmyrah palms.", Province.NORTHERN),
        ColomboLandmark("town_ratnapura", "Ratnapura Gem Bazaar", "රත්නපුර මැණික් වෙළඳපොළ", "Ratnapura", 130f, 120f, LandmarkType.MARKET, "Sabaragamuwa gem trading town & river valley.", Province.SABARAGAMUWA),
        ColomboLandmark("town_kurunegala", "Kurunegala Rock Plaza", "කුරුණෑගල නගරය", "Kurunegala", 118f, -260f, LandmarkType.TRANSPORT, "North Western Province junction below Athugala rock.", Province.NORTH_WESTERN)
    )

    val missionContracts = listOf(
        MissionContract(
            id = "m_fort_galle",
            title = "Fort Station to Galle Face",
            passengerName = "Ruwan Bandara",
            passengerRole = "Office Worker",
            isFemale = false,
            pickupLandmarkId = "fort_station",
            dropoffLandmarkId = "galle_face",
            bonusLkr = 350L,
            requestSinhala = "ආයුබෝවන්! මහත්තයා ගාලු මුවදොරට යන්න පුළුවන්ද?",
            requestSinglish = "Ayubowan! Mahaththaya Galu Muwadorata yanna puluwanda?",
            requestEnglish = "Hello! Sir, can we go to Galle Face Green?"
        ),
        MissionContract(
            id = "m_pettah_hospital",
            title = "Pettah Market Express",
            passengerName = "Nimali Silva",
            passengerRole = "Shopkeeper",
            isFemale = true,
            pickupLandmarkId = "pettah_market",
            dropoffLandmarkId = "national_hospital",
            bonusLkr = 420L,
            requestSinhala = "ආයුබෝවන්! මහත්තයා ජාතික රෝහලට ඉක්මනට යමුද?",
            requestSinglish = "Ayubowan! Mahaththaya Jathika Rohalata ikmanata yamuda?",
            requestEnglish = "Hello! Can we hurry to National Hospital?"
        ),
        MissionContract(
            id = "m_school_kottu",
            title = "After-School Drop",
            passengerName = "Kasun Jayasuriya",
            passengerRole = "Student",
            isFemale = false,
            pickupLandmarkId = "royal_school",
            dropoffLandmarkId = "kottu_corner",
            bonusLkr = 380L,
            requestSinhala = "අයියා බම්බලපිටිය කඩේ ළඟට යමු.",
            requestSinglish = "Ayya Bambalapitiya kade langata yamu.",
            requestEnglish = "Brother, let's go to the Bambalapitiya shop."
        ),
        MissionContract(
            id = "m_galle_pettah",
            title = "Tourist Bazaar Tour",
            passengerName = "Elena & Mark",
            passengerRole = "Tourists",
            isFemale = true,
            pickupLandmarkId = "galle_face",
            dropoffLandmarkId = "pettah_market",
            bonusLkr = 550L,
            requestSinhala = "ආයුබෝවන්! පිටකොටුවට යන්න ගාණ කීයද?",
            requestSinglish = "Ayubowan! Pitakotuwata yanna gana keeyada?",
            requestEnglish = "Hello! How much is the fare to Pettah Market?"
        ),
        MissionContract(
            id = "m_village_fort",
            title = "Morning Village Commute",
            passengerName = "Sunil Jayawardena",
            passengerRole = "Elderly",
            isFemale = false,
            pickupLandmarkId = "kelani_village",
            dropoffLandmarkId = "fort_station",
            bonusLkr = 680L,
            requestSinhala = "පුතා කොටුව ස්ටේෂන් එකට යමුද?",
            requestSinglish = "Putha Kotuwa station ekata yamuda?",
            requestEnglish = "Son, can we go to Fort Railway Station?"
        ),
        MissionContract(
            id = "m_colombo_negombo",
            title = "Lagoon Coast Express",
            passengerName = "Dilani Fernando",
            passengerRole = "Tourist",
            isFemale = true,
            pickupLandmarkId = "fort_station",
            dropoffLandmarkId = "town_negombo",
            bonusLkr = 1450L,
            requestSinhala = "ආයුබෝවන්! මීගමුව වෙරළට යන්න පුළුවන්ද?",
            requestSinglish = "Ayubowan! Meegamuwa weralata yanna puluwanda?",
            requestEnglish = "Hello! Can you take me to Negombo Beach?",
            requiredReputation = 100L
        ),
        MissionContract(
            id = "m_kandy_nuwara_eliya",
            title = "Tea Highlands Climb",
            passengerName = "Tharindu Herath",
            passengerRole = "Tea Planter",
            isFemale = false,
            pickupLandmarkId = "town_kandy",
            dropoffLandmarkId = "town_nuwara_eliya",
            bonusLkr = 2200L,
            requestSinhala = "මහත්තයා නුවරඑළිය තේ වත්තට යමුද?",
            requestSinglish = "Mahaththaya Nuwara Eliya the waththata yamuda?",
            requestEnglish = "Driver, let's climb up to Nuwara Eliya tea estates!",
            requiredReputation = 120L
        ),
        MissionContract(
            id = "m_galle_matara",
            title = "Southern Coast Cruise",
            passengerName = "Amaya Wickramasinghe",
            passengerRole = "Teacher",
            isFemale = true,
            pickupLandmarkId = "town_galle",
            dropoffLandmarkId = "town_matara",
            bonusLkr = 1600L,
            requestSinhala = "මහත්තයා මාතර නගරයට යන්න ගාණ කීයද?",
            requestSinglish = "Mahaththaya Mathara nagarayata yanna gana keeyada?",
            requestEnglish = "How much to go from Galle Fort to Matara?",
            requiredReputation = 110L
        ),
        MissionContract(
            id = "m_anuradhapura_trinco",
            title = "Heritage to Harbor Run",
            passengerName = "Pradeep Senanayake",
            passengerRole = "Photographer",
            isFemale = false,
            pickupLandmarkId = "town_anuradhapura",
            dropoffLandmarkId = "town_trincomalee",
            bonusLkr = 2800L,
            requestSinhala = "ත්‍රිකුණාමලය වරායට යන්න පුළුවන්ද?",
            requestSinglish = "Thrikunamalaya warayata yanna puluwanda?",
            requestEnglish = "Can we ride across to Trincomalee Harbor?",
            requiredReputation = 150L
        )
    )

    fun findSpec(id: String): TukTukSpec =
        tukTukCatalog.firstOrNull { it.id == id } ?: tukTukCatalog.first()

    fun findLandmark(id: String): ColomboLandmark =
        landmarks.firstOrNull { it.id == id } ?: landmarks.first()

    fun findWheelStyle(id: String): CustomizationOption =
        wheelStyles.firstOrNull { it.id == id } ?: wheelStyles.first()

    fun findInteriorTheme(id: String): CustomizationOption =
        interiorThemes.firstOrNull { it.id == id } ?: interiorThemes.first()

    fun findExteriorDecal(id: String): CustomizationOption =
        exteriorDecals.firstOrNull { it.id == id } ?: exteriorDecals.first()

    fun findNearestPetrolOrTownStation(x: Float, z: Float): Pair<Float, Float> {
        val colomboPetrol = findLandmark("ceypetco_petrol")
        var bestX = colomboPetrol.x
        var bestZ = colomboPetrol.z
        var bestDistSq = (x - bestX) * (x - bestX) + (z - bestZ) * (z - bestZ)
        for (town in SriLankaGeography.towns) {
            if (!town.hasPetrolStation) continue
            val sx = town.x + 8f
            val sz = town.z - 8f
            val dSq = (x - sx) * (x - sx) + (z - sz) * (z - sz)
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                bestX = sx
                bestZ = sz
            }
        }
        return bestX to bestZ
    }
}
