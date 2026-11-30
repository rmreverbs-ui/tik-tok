package com.example.data

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class Province(
    val titleEn: String,
    val titleSi: String,
    val accentHex: Long
) {
    WESTERN("Western Province", "බස්නාහිර පළාත", 0xFFD92B2B),
    CENTRAL("Central Province", "මධ්‍යම පළාත", 0xFF2D936C),
    SOUTHERN("Southern Province", "දකුණු පළාත", 0xFF118AB2),
    NORTHERN("Northern Province", "උතුරු පළාත", 0xFFF4A21D),
    EASTERN("Eastern Province", "නැගෙනහිර පළාත", 0xFF06B6D4),
    NORTH_CENTRAL("North Central", "උතුරු මැද පළාත", 0xFFD97706),
    NORTH_WESTERN("North Western", "වයඹ පළාත", 0xFF65A30D),
    SABARAGAMUWA("Sabaragamuwa", "සබරගමුව පළාත", 0xFF059669),
    UVA("Uva Province", "ඌව පළාත", 0xFFEA580C)
}

enum class BiomeType {
    CITY,
    COASTAL,
    TEA_HIGHLANDS,
    VILLAGE_PADDY,
    DRY_FOREST,
    HERITAGE
}

enum class RoadCategory(
    val label: String,
    val widthMeters: Float,
    val speedLimitKmh: Int
) {
    HIGHWAY("Expressway", 13.0f, 95),
    MAIN_ROAD("A-Grade Highway", 11.0f, 70),
    COASTAL_ROAD("Coastal Road", 10.0f, 65),
    MOUNTAIN_ROAD("Hill Switchback", 8.5f, 45),
    VILLAGE_ROAD("Village Road", 7.2f, 45),
    DIRT_ROAD("Estate Dirt Track", 6.2f, 35)
}

data class IslandTown(
    val id: String,
    val name: String,
    val sinhalaName: String,
    val province: Province,
    val x: Float,
    val z: Float,
    val elevationY: Float,
    val biome: BiomeType,
    val hasPetrolStation: Boolean = true,
    val hasGarage: Boolean = false,
    val hasRailwayCrossing: Boolean = false,
    val hasWaterfall: Boolean = false,
    val isCoastal: Boolean = false,
    val description: String
)

data class RoadSegment(
    val fromId: String,
    val toId: String,
    val category: RoadCategory,
    val hasBridge: Boolean = false,
    val hasRoundabout: Boolean = false,
    val hasRailwayCrossing: Boolean = false
)

data class GpsWaypoint(
    val x: Float,
    val z: Float,
    val label: String,
    val sinhalaLabel: String,
    val roadCategory: RoadCategory
)

object SriLankaGeography {

    const val ISLAND_MIN_X = -150f
    const val ISLAND_MAX_X = 680f
    const val ISLAND_MIN_Z = -1200f
    const val ISLAND_MAX_Z = 560f

    // Scaled teardrop outline points (clock-wise) for stylized Sri Lanka island approximation
    val coastOutline: List<Pair<Float, Float>> = listOf(
        -132f to 15f,     // Colombo Galle Face
        -128f to -130f,   // Wattala / Negombo
        -120f to -300f,   // Chilaw
        -112f to -460f,   // Puttalam lagoon
        -95f to -640f,    // Wilpattu coast
        -80f to -780f,    // Mannar
        -60f to -940f,    // Pooneryn
        -50f to -1090f,   // Jaffna West
        40f to -1145f,    // Point Pedro North Tip
        115f to -1045f,   // Chavakachcheri / Jaffna lagoon
        185f to -860f,    // Mullaitivu
        295f to -710f,    // Kuchchaveli
        395f to -600f,    // Trincomalee Bay
        465f to -360f,    // Vakarai
        545f to -150f,    // Batticaloa
        590f to 35f,      // Kalmunai
        575f to 225f,     // Arugam Bay
        455f to 395f,     // Yala / Kirinda
        340f to 475f,     // Hambantota
        220f to 510f,     // Tangalle
        115f to 520f,     // Matara Dondra Head
        18f to 495f,      // Weligama / Unawatuna
        -25f to 450f,     // Galle Fort
        -58f to 360f,     // Hikkaduwa
        -85f to 245f,     // Kalutara / Panadura
        -108f to 145f     // Moratuwa / Dehiwala
    )

    val towns: List<IslandTown> = listOf(
        // WESTERN PROVINCE (10)
        IslandTown("colombo", "Colombo", "කොළඹ", Province.WESTERN, 0f, 0f, 0f, BiomeType.CITY, hasPetrolStation = true, hasGarage = true, hasRailwayCrossing = true, isCoastal = true, description = "Commercial capital with Fort Station, Pettah Market & Galle Face Green."),
        IslandTown("wattala", "Wattala", "වත්තල", Province.WESTERN, -42f, -155f, 0f, BiomeType.CITY, hasPetrolStation = true, isCoastal = true, description = "Busy northern Colombo gateway along Negombo Road."),
        IslandTown("ja_ela", "Ja-Ela", "ජා-ඇල", Province.WESTERN, -65f, -210f, 0f, BiomeType.VILLAGE_PADDY, hasRailwayCrossing = true, description = "Airport corridor town with canals and bustling market junctions."),
        IslandTown("negombo", "Negombo", "මීගමුව", Province.WESTERN, -108f, -280f, 0f, BiomeType.COASTAL, hasGarage = true, isCoastal = true, description = "Golden lagoon coast famous for fishing boats & beach resorts."),
        IslandTown("gampaha", "Gampaha", "ගම්පහ", Province.WESTERN, 38f, -195f, 1.5f, BiomeType.VILLAGE_PADDY, hasRailwayCrossing = true, description = "Leafy commuter town surrounded by paddy fields and botanical gardens."),
        IslandTown("dehiwala", "Dehiwala", "දෙහිවල", Province.WESTERN, -68f, 138f, 0f, BiomeType.CITY, isCoastal = true, description = "Coastal suburb south of Colombo with bustling Galle Road traffic."),
        IslandTown("mount_lavinia", "Mount Lavinia", "ගල්කිස්ස", Province.WESTERN, -76f, 178f, 0.5f, BiomeType.COASTAL, isCoastal = true, description = "Famous golden beach strip & colonial coastal promenade."),
        IslandTown("moratuwa", "Moratuwa", "මොරටුව", Province.WESTERN, -64f, 224f, 0f, BiomeType.CITY, hasRailwayCrossing = true, isCoastal = true, description = "Craftsmanship & university town between ocean and Bolgoda Lake."),
        IslandTown("panadura", "Panadura", "පානදුර", Province.WESTERN, -58f, 272f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Coastal commercial town crossing the Kalu Ganga approach."),
        IslandTown("kalutara", "Kalutara", "කළුතර", Province.WESTERN, -52f, 330f, 1f, BiomeType.COASTAL, hasGarage = true, isCoastal = true, description = "Historic river bridge & gleaming white waterfront stupa."),

        // CENTRAL PROVINCE (7)
        IslandTown("kandy", "Kandy", "මහනුවර", Province.CENTRAL, 195f, -175f, 18f, BiomeType.HERITAGE, hasGarage = true, hasRailwayCrossing = true, description = "Sacred hill capital with lakeside streets & Temple of the Tooth."),
        IslandTown("peradeniya", "Peradeniya", "පේරාදෙණිය", Province.CENTRAL, 165f, -155f, 14f, BiomeType.VILLAGE_PADDY, hasRailwayCrossing = true, description = "Mahaweli river bridge, Royal Botanical Gardens & university town."),
        IslandTown("nuwara_eliya", "Nuwara Eliya", "නුවරඑළිය", Province.CENTRAL, 250f, -20f, 34f, BiomeType.TEA_HIGHLANDS, hasGarage = true, hasWaterfall = true, description = "Misty Little England tea plantations, colonial cottages & lake roads."),
        IslandTown("hatton", "Hatton", "හැටන්", Province.CENTRAL, 178f, -45f, 26f, BiomeType.TEA_HIGHLANDS, hasWaterfall = true, hasRailwayCrossing = true, description = "Winding tea-estate switchbacks near Devon & St. Clair waterfalls."),
        IslandTown("gampola", "Gampola", "ගම්පොළ", Province.CENTRAL, 182f, -110f, 19f, BiomeType.TEA_HIGHLANDS, description = "Scenic valley gateway connecting Kandy to the central hill estates."),
        IslandTown("matale", "Matale", "මාතලේ", Province.CENTRAL, 225f, -255f, 14f, BiomeType.VILLAGE_PADDY, description = "Spice gardens, forested hills & Aluvihara heritage route."),
        IslandTown("dambulla", "Dambulla", "දඹුල්ල", Province.CENTRAL, 220f, -355f, 8f, BiomeType.HERITAGE, hasGarage = true, description = "Golden Cave Temple crossroads & island wholesale produce hub."),

        // SOUTHERN PROVINCE (7)
        IslandTown("hikkaduwa", "Hikkaduwa", "හික්කඩුව", Province.SOUTHERN, -28f, 392f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Coral reef surf town lined with beachfront cafes and coconut palms."),
        IslandTown("galle", "Galle", "ගාල්ල", Province.SOUTHERN, -8f, 442f, 0.5f, BiomeType.HERITAGE, hasGarage = true, hasRailwayCrossing = true, isCoastal = true, description = "UNESCO Dutch Fort ramparts, lighthouse & bustling coastal terminal."),
        IslandTown("unawatuna", "Unawatuna", "උණවටුන", Province.SOUTHERN, 18f, 464f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Crescent bay beach tucked behind lush coastal headland."),
        IslandTown("weligama", "Weligama", "වැලිගම", Province.SOUTHERN, 66f, 488f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Stilt fishermen & gentle beginner surf bay along the south coast."),
        IslandTown("matara", "Matara", "මාතර", Province.SOUTHERN, 120f, 496f, 0f, BiomeType.CITY, hasGarage = true, hasRailwayCrossing = true, isCoastal = true, description = "Southern terminus with Nilwala bridge & Paravi Duwa temple."),
        IslandTown("tangalle", "Tangalle", "තංගල්ල", Province.SOUTHERN, 222f, 482f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Quiet southern coves, lagoons & palm-fringed coastal highway."),
        IslandTown("hambantota", "Hambantota", "හම්බන්තොට", Province.SOUTHERN, 330f, 446f, 0.5f, BiomeType.COASTAL, hasGarage = true, isCoastal = true, description = "Wide southern expressway junction, port & salt pan plains."),

        // NORTHERN PROVINCE (7)
        IslandTown("vavuniya", "Vavuniya", "වවුනියාව", Province.NORTHERN, 145f, -660f, 3f, BiomeType.DRY_FOREST, hasGarage = true, hasRailwayCrossing = true, description = "Northern gateway town along the A9 highway."),
        IslandTown("mannar", "Mannar", "මන්නාරම", Province.NORTHERN, -45f, -755f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Baobab trees, causeway bridge & windswept northwestern coast."),
        IslandTown("mullaitivu", "Mullaitivu", "මුලතිව්", Province.NORTHERN, 185f, -845f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Lagoon & tranquil northeastern fishing coastline."),
        IslandTown("kilinochchi", "Kilinochchi", "කිලිනොච්චිය", Province.NORTHERN, 95f, -895f, 1.5f, BiomeType.VILLAGE_PADDY, hasRailwayCrossing = true, description = "Agricultural plains along the Jaffna highway & rail line."),
        IslandTown("chavakachcheri", "Chavakachcheri", "චාවකච්චේරි", Province.NORTHERN, 88f, -1015f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Peninsula market town beside Elephant Pass lagoon."),
        IslandTown("jaffna", "Jaffna", "යාපනය", Province.NORTHERN, 24f, -1075f, 0f, BiomeType.HERITAGE, hasGarage = true, hasRailwayCrossing = true, isCoastal = true, description = "Palmyrah groves, Nallur temple towers & Dutch Fort peninsula."),
        IslandTown("point_pedro", "Point Pedro", "පේදුරුතුඩුව", Province.NORTHERN, 58f, -1125f, 0f, BiomeType.COASTAL, isCoastal = true, description = "Northernmost coastal tip of Sri Lanka facing the Palk Strait."),

        // EASTERN PROVINCE (5)
        IslandTown("trincomalee", "Trincomalee", "ත්‍රිකුණාමලය", Province.EASTERN, 385f, -590f, 0.5f, BiomeType.COASTAL, hasGarage = true, isCoastal = true, description = "Deep natural harbor, Koneswaram cliff temple & Nilaveli sands."),
        IslandTown("batticaloa", "Batticaloa", "මඩකලපුව", Province.EASTERN, 515f, -155f, 0f, BiomeType.COASTAL, hasGarage = true, hasRailwayCrossing = true, isCoastal = true, description = "Singing fish lagoon bridges, Kallady beach & eastern fort."),
        IslandTown("kalmunai", "Kalmunai", "කල්මුනේ", Province.EASTERN, 560f, 25f, 0f, BiomeType.CITY, isCoastal = true, description = "Vibrant eastern coastal bazaar & coconut belt."),
        IslandTown("ampara", "Ampara", "අම්පාර", Province.EASTERN, 470f, 65f, 3f, BiomeType.VILLAGE_PADDY, hasGarage = true, description = "Lush Gal Oya paddy heartland & reservoir plains."),
        IslandTown("arugam_bay", "Arugam Bay", "ආරුගම් බොක්ක", Province.EASTERN, 550f, 220f, 0f, BiomeType.COASTAL, isCoastal = true, description = "World-famous east coast surfing bay & relaxed beach village."),

        // NORTH CENTRAL PROVINCE (5)
        IslandTown("kekirawa", "Kekirawa", "කැකිරාව", Province.NORTH_CENTRAL, 185f, -430f, 5f, BiomeType.VILLAGE_PADDY, description = "Ancient tank country crossroads between Dambulla and Anuradhapura."),
        IslandTown("habarana", "Habarana", "හබරණ", Province.NORTH_CENTRAL, 265f, -405f, 4f, BiomeType.DRY_FOREST, description = "Forest safari junction linking Polonnaruwa & Trincomalee."),
        IslandTown("polonnaruwa", "Polonnaruwa", "පොළොන්නරුව", Province.NORTH_CENTRAL, 355f, -345f, 4f, BiomeType.HERITAGE, hasGarage = true, description = "Parakrama Samudra lake bund & ancient royal citadel ruins."),
        IslandTown("anuradhapura", "Anuradhapura", "අනුරාධපුර", Province.NORTH_CENTRAL, 125f, -515f, 3f, BiomeType.HERITAGE, hasGarage = true, hasRailwayCrossing = true, description = "Sacred white stupas, ancient tanks & shaded heritage avenues."),
        IslandTown("medawachchiya", "Medawachchiya", "මැදවච්චිය", Province.NORTH_CENTRAL, 142f, -585f, 3f, BiomeType.DRY_FOREST, hasRailwayCrossing = true, description = "Northern fork connecting Mannar, Trinco & Vavuniya."),

        // NORTH WESTERN PROVINCE (4)
        IslandTown("chilaw", "Chilaw", "හලාවත", Province.NORTH_WESTERN, -95f, -380f, 0f, BiomeType.COASTAL, hasRailwayCrossing = true, isCoastal = true, description = "West-coast fishing harbor, lagoon bridges & Munneswaram temple."),
        IslandTown("puttalam", "Puttalam", "පුත්තලම", Province.NORTH_WESTERN, -82f, -490f, 0f, BiomeType.COASTAL, hasGarage = true, isCoastal = true, description = "Lagoon salt flats, wind turbines & northwestern highway hub."),
        IslandTown("kuliyapitiya", "Kuliyapitiya", "කුලියාපිටිය", Province.NORTH_WESTERN, 28f, -310f, 4f, BiomeType.VILLAGE_PADDY, description = "Coconut triangle town with shaded village junctions."),
        IslandTown("kurunegala", "Kurunegala", "කුරුණෑගල", Province.NORTH_WESTERN, 118f, -260f, 8f, BiomeType.CITY, hasGarage = true, hasRailwayCrossing = true, description = "Elephant Rock city & central-northwest transport hub."),

        // SABARAGAMUWA PROVINCE (4)
        IslandTown("kegalle", "Kegalle", "කෑගල්ල", Province.SABARAGAMUWA, 108f, -150f, 9f, BiomeType.VILLAGE_PADDY, description = "Spice & rubber hills along the Colombo–Kandy highway."),
        IslandTown("ratnapura", "Ratnapura", "රත්නපුර", Province.SABARAGAMUWA, 130f, 120f, 10f, BiomeType.HERITAGE, hasGarage = true, hasWaterfall = true, description = "City of Gems nestled among misty Sabaragamuwa valleys."),
        IslandTown("balangoda", "Balangoda", "බලන්ගොඩ", Province.SABARAGAMUWA, 215f, 155f, 18f, BiomeType.TEA_HIGHLANDS, hasWaterfall = true, description = "Scenic foothill plateau climbing toward Haputale."),
        IslandTown("embilipitiya", "Embilipitiya", "ඇඹිලිපිටිය", Province.SABARAGAMUWA, 235f, 305f, 6f, BiomeType.VILLAGE_PADDY, description = "Udawalawe tank plains & southern agricultural market."),

        // UVA PROVINCE (5)
        IslandTown("badulla", "Badulla", "බදුල්ල", Province.UVA, 345f, -5f, 24f, BiomeType.TEA_HIGHLANDS, hasGarage = true, hasWaterfall = true, hasRailwayCrossing = true, description = "Uva mountain capital surrounded by Dunhinda falls & terraced hills."),
        IslandTown("bandarawela", "Bandarawela", "බණ්ඩාරවෙල", Province.UVA, 310f, 75f, 28f, BiomeType.TEA_HIGHLANDS, hasRailwayCrossing = true, description = "Cool hill station market with crisp mountain breeze."),
        IslandTown("ella", "Ella", "ඇල්ල", Province.UVA, 345f, 110f, 30f, BiomeType.TEA_HIGHLANDS, hasWaterfall = true, hasRailwayCrossing = true, description = "Nine Arch bridge views, Ravana waterfall & misty gap highway."),
        IslandTown("haputale", "Haputale", "හපුතලේ", Province.UVA, 275f, 115f, 32f, BiomeType.TEA_HIGHLANDS, hasRailwayCrossing = true, description = "Dramatic ridge road overlooking southern plains & cloud mist."),
        IslandTown("monaragala", "Monaragala", "මොණරාගල", Province.UVA, 435f, 185f, 10f, BiomeType.DRY_FOREST, description = "Forested Uva frontier highway linking highlands to Arugam Bay.")
    )

    val roads: List<RoadSegment> = listOf(
        // Western Coastal A2 + Southern Expressway links
        RoadSegment("colombo", "dehiwala", RoadCategory.MAIN_ROAD, hasRoundabout = true),
        RoadSegment("dehiwala", "mount_lavinia", RoadCategory.COASTAL_ROAD),
        RoadSegment("mount_lavinia", "moratuwa", RoadCategory.COASTAL_ROAD, hasRailwayCrossing = true),
        RoadSegment("moratuwa", "panadura", RoadCategory.COASTAL_ROAD, hasBridge = true),
        RoadSegment("panadura", "kalutara", RoadCategory.COASTAL_ROAD, hasBridge = true),
        RoadSegment("kalutara", "hikkaduwa", RoadCategory.COASTAL_ROAD),
        RoadSegment("hikkaduwa", "galle", RoadCategory.COASTAL_ROAD, hasRoundabout = true),
        RoadSegment("colombo", "galle", RoadCategory.HIGHWAY, hasBridge = true), // Southern Expressway E01
        RoadSegment("galle", "unawatuna", RoadCategory.COASTAL_ROAD),
        RoadSegment("unawatuna", "weligama", RoadCategory.COASTAL_ROAD),
        RoadSegment("weligama", "matara", RoadCategory.COASTAL_ROAD, hasBridge = true),
        RoadSegment("galle", "matara", RoadCategory.HIGHWAY), // E01 Extension
        RoadSegment("matara", "tangalle", RoadCategory.COASTAL_ROAD),
        RoadSegment("tangalle", "hambantota", RoadCategory.HIGHWAY, hasRoundabout = true),

        // Colombo North-West Coastal A3
        RoadSegment("colombo", "wattala", RoadCategory.MAIN_ROAD, hasBridge = true),
        RoadSegment("wattala", "ja_ela", RoadCategory.MAIN_ROAD, hasRailwayCrossing = true),
        RoadSegment("ja_ela", "negombo", RoadCategory.COASTAL_ROAD, hasRoundabout = true),
        RoadSegment("negombo", "chilaw", RoadCategory.COASTAL_ROAD, hasBridge = true),
        RoadSegment("chilaw", "puttalam", RoadCategory.COASTAL_ROAD),
        RoadSegment("puttalam", "anuradhapura", RoadCategory.MAIN_ROAD),
        RoadSegment("puttalam", "mannar", RoadCategory.DIRT_ROAD, hasBridge = true),
        RoadSegment("ja_ela", "gampaha", RoadCategory.VILLAGE_ROAD),
        RoadSegment("colombo", "gampaha", RoadCategory.MAIN_ROAD, hasRailwayCrossing = true),
        RoadSegment("gampaha", "kuliyapitiya", RoadCategory.VILLAGE_ROAD),
        RoadSegment("chilaw", "kuliyapitiya", RoadCategory.VILLAGE_ROAD),
        RoadSegment("kuliyapitiya", "kurunegala", RoadCategory.MAIN_ROAD),

        // Colombo - Kandy A1 & Central Highlands
        RoadSegment("gampaha", "kegalle", RoadCategory.MAIN_ROAD, hasRoundabout = true),
        RoadSegment("kegalle", "peradeniya", RoadCategory.MAIN_ROAD, hasBridge = true),
        RoadSegment("peradeniya", "kandy", RoadCategory.MAIN_ROAD, hasRoundabout = true),
        RoadSegment("kurunegala", "kandy", RoadCategory.MAIN_ROAD, hasMountainPass = false),
        RoadSegment("kurunegala", "dambulla", RoadCategory.MAIN_ROAD),
        RoadSegment("kandy", "matale", RoadCategory.MAIN_ROAD),
        RoadSegment("matale", "dambulla", RoadCategory.MAIN_ROAD),
        RoadSegment("peradeniya", "gampola", RoadCategory.MOUNTAIN_ROAD, hasBridge = true),
        RoadSegment("gampola", "hatton", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("gampola", "nuwara_eliya", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("hatton", "nuwara_eliya", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("nuwara_eliya", "badulla", RoadCategory.MOUNTAIN_ROAD, hasBridge = true),
        RoadSegment("nuwara_eliya", "bandarawela", RoadCategory.MOUNTAIN_ROAD),

        // Sabaragamuwa & Uva Connections
        RoadSegment("colombo", "ratnapura", RoadCategory.MAIN_ROAD, hasBridge = true),
        RoadSegment("ratnapura", "hatton", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("ratnapura", "balangoda", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("balangoda", "haputale", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("balangoda", "embilipitiya", RoadCategory.VILLAGE_ROAD),
        RoadSegment("embilipitiya", "hambantota", RoadCategory.MAIN_ROAD),
        RoadSegment("embilipitiya", "matara", RoadCategory.VILLAGE_ROAD),
        RoadSegment("haputale", "bandarawela", RoadCategory.MOUNTAIN_ROAD, hasRailwayCrossing = true),
        RoadSegment("bandarawela", "ella", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("bandarawela", "badulla", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("ella", "badulla", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("ella", "monaragala", RoadCategory.MOUNTAIN_ROAD),
        RoadSegment("monaragala", "hambantota", RoadCategory.MAIN_ROAD),
        RoadSegment("monaragala", "ampara", RoadCategory.MAIN_ROAD),
        RoadSegment("monaragala", "arugam_bay", RoadCategory.VILLAGE_ROAD),

        // North Central & Northern Highway A9 + Eastern Coast
        RoadSegment("dambulla", "kekirawa", RoadCategory.MAIN_ROAD),
        RoadSegment("dambulla", "habarana", RoadCategory.MAIN_ROAD, hasRoundabout = true),
        RoadSegment("kekirawa", "anuradhapura", RoadCategory.MAIN_ROAD),
        RoadSegment("habarana", "polonnaruwa", RoadCategory.MAIN_ROAD),
        RoadSegment("habarana", "trincomalee", RoadCategory.MAIN_ROAD),
        RoadSegment("polonnaruwa", "batticaloa", RoadCategory.MAIN_ROAD, hasBridge = true),
        RoadSegment("batticaloa", "kalmunai", RoadCategory.COASTAL_ROAD, hasBridge = true),
        RoadSegment("kalmunai", "ampara", RoadCategory.VILLAGE_ROAD),
        RoadSegment("kalmunai", "arugam_bay", RoadCategory.COASTAL_ROAD, hasBridge = true),
        RoadSegment("trincomalee", "mullaitivu", RoadCategory.COASTAL_ROAD, hasBridge = true),
        RoadSegment("anuradhapura", "medawachchiya", RoadCategory.MAIN_ROAD),
        RoadSegment("medawachchiya", "trincomalee", RoadCategory.MAIN_ROAD),
        RoadSegment("medawachchiya", "mannar", RoadCategory.MAIN_ROAD),
        RoadSegment("medawachchiya", "vavuniya", RoadCategory.MAIN_ROAD, hasRailwayCrossing = true),
        RoadSegment("vavuniya", "mullaitivu", RoadCategory.VILLAGE_ROAD),
        RoadSegment("vavuniya", "kilinochchi", RoadCategory.MAIN_ROAD),
        RoadSegment("mannar", "kilinochchi", RoadCategory.COASTAL_ROAD),
        RoadSegment("kilinochchi", "mullaitivu", RoadCategory.VILLAGE_ROAD),
        RoadSegment("kilinochchi", "chavakachcheri", RoadCategory.MAIN_ROAD, hasBridge = true),
        RoadSegment("chavakachcheri", "jaffna", RoadCategory.MAIN_ROAD, hasRoundabout = true),
        RoadSegment("jaffna", "point_pedro", RoadCategory.COASTAL_ROAD)
    )

    private fun RoadSegment(
        fromId: String,
        toId: String,
        category: RoadCategory,
        hasMountainPass: Boolean = false
    ) = RoadSegment(
        fromId = fromId,
        toId = toId,
        category = category,
        hasBridge = hasMountainPass
    )

    private val townById: Map<String, IslandTown> = towns.associateBy { it.id }

    fun findTown(id: String): IslandTown = townById[id] ?: towns.first()

    fun findNearestTown(x: Float, z: Float): IslandTown =
        towns.minByOrNull { (it.x - x) * (it.x - x) + (it.z - z) * (it.z - z) } ?: towns.first()

    /**
     * Smooth terrain elevation model across Sri Lanka:
     * - Coastal/Western/Northern plains sit at y = 0.
     * - Central Highlands (Kandy, Hatton, Nuwara Eliya, Ella, Haputale, Badulla) rise smoothly up to ~34m.
     * - Colombo detailed 6x6 district stays strictly flat at y = 0 for crisp urban streets.
     */
    fun sampleGroundHeight(x: Float, z: Float): Float {
        // Keep Colombo district (-150..140, -140..140) completely flat at y = 0
        if (x in -150f..140f && z in -140f..140f) return 0f

        var weightedSum = 0f
        var totalWeight = 0f
        for (town in towns) {
            val dx = x - town.x
            val dz = z - town.z
            val dSq = dx * dx + dz * dz
            if (dSq < 1f) return town.elevationY
            val w = 1f / (dSq + 1600f)
            weightedSum += town.elevationY * w
            totalWeight += w
        }
        val baseHeight = if (totalWeight > 0f) weightedSum / totalWeight else 0f
        // Smooth blend out of flat Colombo district
        val distOutsideColombo = max(
            max(0f, abs(x) - 135f),
            max(0f, abs(z) - 135f)
        )
        val colomboBlend = (distOutsideColombo / 65f).coerceIn(0f, 1f)
        return baseHeight * colomboBlend
    }

    fun isInsideIslandApprox(x: Float, z: Float): Boolean {
        var inside = false
        var j = coastOutline.size - 1
        for (i in coastOutline.indices) {
            val xi = coastOutline[i].first
            val zi = coastOutline[i].second
            val xj = coastOutline[j].first
            val zj = coastOutline[j].second
            val intersect = ((zi > z) != (zj > z)) &&
                (x < (xj - xi) * (z - zi) / ((zj - zi).takeIf { abs(it) > 0.0001f } ?: 0.0001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    /**
     * Shortest-path GPS route between any two world coordinates using the 54-town Sri Lanka road graph.
     */
    fun computeGpsRoute(startX: Float, startZ: Float, goalX: Float, goalZ: Float): List<GpsWaypoint> {
        val startTown = findNearestTown(startX, startZ)
        val goalTown = findNearestTown(goalX, goalZ)
        if (startTown.id == goalTown.id) {
            return listOf(
                GpsWaypoint(
                    x = goalX,
                    z = goalZ,
                    label = goalTown.name,
                    sinhalaLabel = goalTown.sinhalaName,
                    roadCategory = RoadCategory.MAIN_ROAD
                )
            )
        }

        val adj = HashMap<String, MutableList<Pair<String, RoadSegment>>>()
        for (r in roads) {
            adj.getOrPut(r.fromId) { mutableListOf() }.add(r.toId to r)
            adj.getOrPut(r.toId) { mutableListOf() }.add(r.fromId to r)
        }

        val dist = HashMap<String, Float>()
        val prev = HashMap<String, Pair<String, RoadSegment>>()
        val visited = HashSet<String>()
        for (t in towns) dist[t.id] = Float.MAX_VALUE
        dist[startTown.id] = 0f

        while (visited.size < towns.size) {
            var u: String? = null
            var best = Float.MAX_VALUE
            for ((id, d) in dist) {
                if (id !in visited && d < best) {
                    best = d
                    u = id
                }
            }
            if (u == null || u == goalTown.id) break
            visited.add(u)
            val ut = findTown(u)
            for ((v, seg) in adj[u].orEmpty()) {
                if (v in visited) continue
                val vt = findTown(v)
                val segLen = hypot(vt.x - ut.x, vt.z - ut.z)
                val speedBias = when (seg.category) {
                    RoadCategory.HIGHWAY -> 0.72f
                    RoadCategory.MAIN_ROAD -> 0.88f
                    RoadCategory.COASTAL_ROAD -> 0.95f
                    RoadCategory.MOUNTAIN_ROAD -> 1.15f
                    RoadCategory.VILLAGE_ROAD -> 1.12f
                    RoadCategory.DIRT_ROAD -> 1.30f
                }
                val alt = best + segLen * speedBias
                if (alt < (dist[v] ?: Float.MAX_VALUE)) {
                    dist[v] = alt
                    prev[v] = u to seg
                }
            }
        }

        val chain = ArrayList<GpsWaypoint>()
        var cur: String? = goalTown.id
        while (cur != null && cur != startTown.id) {
            val edge = prev[cur] ?: break
            val t = findTown(cur)
            chain.add(GpsWaypoint(t.x, t.z, t.name, t.sinhalaName, edge.second.category))
            cur = edge.first
        }
        chain.reverse()
        if (chain.isEmpty()) {
            chain.add(GpsWaypoint(goalX, goalZ, goalTown.name, goalTown.sinhalaName, RoadCategory.MAIN_ROAD))
        } else {
            val last = chain.last()
            chain[chain.lastIndex] = last.copy(x = goalX, z = goalZ)
        }
        return chain
    }

    /**
     * Distance from point (px, pz) to nearest inter-city road segment or Colombo urban grid.
     */
    fun distanceToNearestRoad(px: Float, pz: Float): Float {
        if (px in -118f..118f && pz in -118f..118f) {
            return 0f
        }
        var minD = Float.MAX_VALUE
        for (seg in roads) {
            val a = findTown(seg.fromId)
            val b = findTown(seg.toId)
            val d = pointToSegmentDist(px, pz, a.x, a.z, b.x, b.z)
            if (d < minD) minD = d
        }
        return minD
    }

    fun pointToSegmentDist(px: Float, pz: Float, ax: Float, az: Float, bx: Float, bz: Float): Float {
        val abx = bx - ax
        val abz = bz - az
        val lenSq = abx * abx + abz * abz
        if (lenSq < 0.001f) return sqrt((px - ax) * (px - ax) + (pz - az) * (pz - az))
        val t = (((px - ax) * abx + (pz - az) * abz) / lenSq).coerceIn(0f, 1f)
        val cx = ax + abx * t
        val cz = az + abz * t
        return hypot(px - cx, pz - cz)
    }
}
