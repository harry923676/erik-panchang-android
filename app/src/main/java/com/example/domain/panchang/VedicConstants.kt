package com.example.domain.panchang

data class CityLocation(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

data class RashiInfo(
    val index: Int,
    val sanskritName: String,
    val englishName: String,
    val lord: String,
    val element: String,
    val symbol: String
)

data class NakshatraInfo(
    val index: Int,
    val name: String,
    val lord: String,
    val deity: String,
    val rashiName: String,
    val gana: Int, // 0 = Deva, 1 = Manushya, 2 = Rakshasa
    val nadi: Int, // 0 = Aadi, 1 = Madhya, 2 = Antya
    val yoni: Int  // 0..13
)

object VedicConstants {

    val DEFAULT_CITY = CityLocation("New Delhi", "Delhi, India", 28.6139, 77.2090, "Asia/Kolkata")

    val CITY_CATALOG: List<CityLocation> = listOf(
        DEFAULT_CITY,
        CityLocation("Mumbai", "Maharashtra, India", 19.0760, 72.8777, "Asia/Kolkata"),
        CityLocation("Varanasi", "Uttar Pradesh, India", 25.3176, 82.9739, "Asia/Kolkata"),
        CityLocation("Ujjain", "Madhya Pradesh, India", 23.1765, 75.7885, "Asia/Kolkata"),
        CityLocation("Bengaluru", "Karnataka, India", 12.9716, 77.5946, "Asia/Kolkata"),
        CityLocation("Chennai", "Tamil Nadu, India", 13.0827, 80.2707, "Asia/Kolkata"),
        CityLocation("Kolkata", "West Bengal, India", 22.5726, 88.3639, "Asia/Kolkata"),
        CityLocation("Hyderabad", "Telangana, India", 17.3850, 78.4867, "Asia/Kolkata"),
        CityLocation("Jaipur", "Rajasthan, India", 26.9124, 75.7873, "Asia/Kolkata"),
        CityLocation("Ahmedabad", "Gujarat, India", 23.0225, 72.5714, "Asia/Kolkata"),
        CityLocation("Pune", "Maharashtra, India", 18.5204, 73.8567, "Asia/Kolkata"),
        CityLocation("Lucknow", "Uttar Pradesh, India", 26.8467, 80.9462, "Asia/Kolkata"),
        CityLocation("Ayodhya", "Uttar Pradesh, India", 26.7922, 82.1998, "Asia/Kolkata"),
        CityLocation("Prayagraj", "Uttar Pradesh, India", 25.4358, 81.8463, "Asia/Kolkata"),
        CityLocation("Haridwar", "Uttarakhand, India", 29.9457, 78.1642, "Asia/Kolkata"),
        CityLocation("Rishikesh", "Uttarakhand, India", 30.0869, 78.2676, "Asia/Kolkata"),
        CityLocation("Mathura", "Uttar Pradesh, India", 27.4924, 77.6737, "Asia/Kolkata"),
        CityLocation("Tirupati", "Andhra Pradesh, India", 13.6288, 79.4192, "Asia/Kolkata"),
        CityLocation("Madurai", "Tamil Nadu, India", 9.9252, 78.1198, "Asia/Kolkata"),
        CityLocation("Kochi", "Kerala, India", 9.9312, 76.2673, "Asia/Kolkata"),
        CityLocation("Puri", "Odisha, India", 19.8135, 85.8312, "Asia/Kolkata"),
        CityLocation("Guwahati", "Assam, India", 26.1445, 91.7362, "Asia/Kolkata"),
        CityLocation("Chandigarh", "Punjab, India", 30.7333, 76.7794, "Asia/Kolkata"),
        CityLocation("Patna", "Bihar, India", 25.5941, 85.1376, "Asia/Kolkata"),
        CityLocation("Indore", "Madhya Pradesh, India", 22.7196, 75.8577, "Asia/Kolkata"),
        CityLocation("Bhopal", "Madhya Pradesh, India", 23.2599, 77.4126, "Asia/Kolkata"),
        CityLocation("Nagpur", "Maharashtra, India", 21.1458, 79.0882, "Asia/Kolkata"),
        CityLocation("Surat", "Gujarat, India", 21.1702, 72.8311, "Asia/Kolkata"),
        CityLocation("Kathmandu", "Nepal", 27.7172, 85.3240, "Asia/Kathmandu"),
        CityLocation("London", "United Kingdom", 51.5072, -0.1276, "Europe/London"),
        CityLocation("New York", "United States", 40.7128, -74.0060, "America/New_York"),
        CityLocation("San Francisco", "United States", 37.7749, -122.4194, "America/Los_Angeles"),
        CityLocation("Chicago", "United States", 41.8781, -87.6298, "America/Chicago"),
        CityLocation("Toronto", "Canada", 43.6532, -79.3832, "America/Toronto"),
        CityLocation("Dubai", "United Arab Emirates", 25.2048, 55.2708, "Asia/Dubai"),
        CityLocation("Singapore", "Singapore", 1.3521, 103.8198, "Asia/Singapore"),
        CityLocation("Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney"),
        CityLocation("Melbourne", "Australia", -37.8136, 144.9631, "Australia/Melbourne"),
        CityLocation("Tokyo", "Japan", 35.6762, 139.6503, "Asia/Tokyo")
    )

    val TITHI_NAMES = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima",
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Amavasya"
    )

    val SHORT_TITHI_NAMES = listOf(
        "Prat", "Dwit", "Trit", "Chat", "Panc",
        "Shas", "Sapt", "Asht", "Nava", "Dash",
        "Ekad", "Dwad", "Tray", "Ch14", "Purn",
        "Prat", "Dwit", "Trit", "Chat", "Panc",
        "Shas", "Sapt", "Asht", "Nava", "Dash",
        "Ekad", "Dwad", "Tray", "Ch14", "Amav"
    )

    val RASHIS = listOf(
        RashiInfo(0, "Mesha", "Aries", "Mangal", "Fire", "♈"),
        RashiInfo(1, "Vrishabha", "Taurus", "Shukra", "Earth", "♉"),
        RashiInfo(2, "Mithuna", "Gemini", "Budha", "Air", "♊"),
        RashiInfo(3, "Karka", "Cancer", "Chandra", "Water", "♋"),
        RashiInfo(4, "Simha", "Leo", "Surya", "Fire", "♌"),
        RashiInfo(5, "Kanya", "Virgo", "Budha", "Earth", "♍"),
        RashiInfo(6, "Tula", "Libra", "Shukra", "Air", "♎"),
        RashiInfo(7, "Vrishchika", "Scorpio", "Mangal", "Water", "♏"),
        RashiInfo(8, "Dhanu", "Sagittarius", "Guru", "Fire", "♐"),
        RashiInfo(9, "Makara", "Capricorn", "Shani", "Earth", "♑"),
        RashiInfo(10, "Kumbha", "Aquarius", "Shani", "Air", "♒"),
        RashiInfo(11, "Meena", "Pisces", "Guru", "Water", "♓")
    )

    val NAKSHATRAS = listOf(
        NakshatraInfo(0, "Ashwini", "Ketu", "Ashwini Kumaras", "Mesha", 0, 0, 0),
        NakshatraInfo(1, "Bharani", "Shukra", "Yama", "Mesha", 1, 1, 1),
        NakshatraInfo(2, "Krittika", "Surya", "Agni", "Mesha / Vrishabha", 2, 2, 2),
        NakshatraInfo(3, "Rohini", "Chandra", "Brahma", "Vrishabha", 1, 2, 3),
        NakshatraInfo(4, "Mrigashira", "Mangal", "Soma", "Vrishabha / Mithuna", 0, 1, 3),
        NakshatraInfo(5, "Ardra", "Rahu", "Rudra", "Mithuna", 1, 0, 4),
        NakshatraInfo(6, "Punarvasu", "Guru", "Aditi", "Mithuna / Karka", 0, 0, 5),
        NakshatraInfo(7, "Pushya", "Shani", "Brihaspati", "Karka", 0, 1, 2),
        NakshatraInfo(8, "Ashlesha", "Budha", "Nagas", "Karka", 2, 2, 5),
        NakshatraInfo(9, "Magha", "Ketu", "Pitris", "Simha", 2, 2, 6),
        NakshatraInfo(10, "Purva Phalguni", "Shukra", "Bhaga", "Simha", 1, 1, 6),
        NakshatraInfo(11, "Uttara Phalguni", "Surya", "Aryaman", "Simha / Kanya", 1, 0, 7),
        NakshatraInfo(12, "Hasta", "Chandra", "Savitar", "Kanya", 0, 0, 8),
        NakshatraInfo(13, "Chitra", "Mangal", "Tvastar", "Kanya / Tula", 2, 1, 9),
        NakshatraInfo(14, "Swati", "Rahu", "Vayu", "Tula", 0, 2, 8),
        NakshatraInfo(15, "Vishakha", "Guru", "Indra-Agni", "Tula / Vrishchika", 2, 2, 9),
        NakshatraInfo(16, "Anuradha", "Shani", "Mitra", "Vrishchika", 0, 1, 10),
        NakshatraInfo(17, "Jyeshtha", "Budha", "Indra", "Vrishchika", 2, 0, 10),
        NakshatraInfo(18, "Mula", "Ketu", "Nirrti", "Dhanu", 2, 0, 4),
        NakshatraInfo(19, "Purva Ashadha", "Shukra", "Apas", "Dhanu", 1, 1, 11),
        NakshatraInfo(20, "Uttara Ashadha", "Surya", "Vishvedevas", "Dhanu / Makara", 1, 2, 12),
        NakshatraInfo(21, "Shravana", "Chandra", "Vishnu", "Makara", 0, 2, 11),
        NakshatraInfo(22, "Dhanishta", "Mangal", "Vasus", "Makara / Kumbha", 2, 1, 13),
        NakshatraInfo(23, "Shatabhisha", "Rahu", "Varuna", "Kumbha", 2, 0, 0),
        NakshatraInfo(24, "Purva Bhadrapada", "Guru", "Aja Ekapada", "Kumbha / Meena", 1, 0, 13),
        NakshatraInfo(25, "Uttara Bhadrapada", "Shani", "Ahir Budhnya", "Meena", 1, 1, 7),
        NakshatraInfo(26, "Revati", "Budha", "Pushan", "Meena", 0, 2, 1)
    )

    val YOGA_NAMES = listOf(
        "Vishkambha", "Priti", "Ayushman", "Saubhagya", "Shobhana",
        "Atiganda", "Sukarma", "Dhriti", "Shula", "Ganda",
        "Vriddhi", "Dhruva", "Vyaghata", "Harshana", "Vajra",
        "Siddhi", "Vyatipata", "Variyan", "Parigha", "Shiva",
        "Siddha", "Sadhya", "Shubha", "Shukla", "Brahma",
        "Indra", "Vaidhriti"
    )

    // 11 distinct Karanas: 0..6 are movable (Chara), 7..10 are fixed (Sthira)
    val KARANA_NAMES = listOf(
        "Bava", "Balava", "Kaulava", "Taitila", "Garaja", "Vanija", "Vishti (Bhadra)",
        "Shakuni", "Chatushpada", "Naga", "Kimstughna"
    )

    val LUNAR_MONTHS = listOf(
        "Chaitra", "Vaishakha", "Jyeshtha", "Ashadha",
        "Shravana", "Bhadrapada", "Ashwin", "Kartik",
        "Margashirsha", "Pausha", "Magha", "Phalguna"
    )

    val RITUS = listOf(
        "Vasanta (Spring)", "Grishma (Summer)", "Varsha (Monsoon)",
        "Sharad (Autumn)", "Hemanta (Pre-Winter)", "Shishira (Winter)"
    )

    // Day of week: Calendar.SUNDAY=1 .. SATURDAY=7 -> index 0..6
    val VARA_SANSKRIT = listOf(
        "Ravivara", "Somavara", "Mangalavara", "Budhavara",
        "Guruvara", "Shukravara", "Shanivara"
    )

    val DISHA_SHOOL = listOf(
        "West", "East", "North", "North", "South", "West", "East"
    )

    // Segment indices (1-based out of 8 daytime segments) for Rahu, Yamaganda, Gulikai
    val RAHU_SEGMENT = listOf(8, 2, 7, 5, 6, 4, 3)
    val YAMAGANDA_SEGMENT = listOf(5, 4, 3, 2, 1, 7, 6)
    val GULIKAI_SEGMENT = listOf(7, 6, 5, 4, 3, 2, 1)

    // Choghadiya order cyclic sequence: Udveg, Char, Labh, Amrit, Kaal, Shubh, Rog
    val CHOGHADIYA_CYCLE = listOf("Udveg", "Char", "Labh", "Amrit", "Kaal", "Shubh", "Rog")
    // Day start index in CHOGHADIYA_CYCLE for Sun..Sat
    val DAY_CHOGHADIYA_START = listOf(0, 3, 6, 2, 5, 1, 4)
    // Night cycle: Shubh, Amrit, Char, Rog, Kaal, Labh, Udveg
    val NIGHT_CHOGHADIYA_CYCLE = listOf("Shubh", "Amrit", "Char", "Rog", "Kaal", "Labh", "Udveg")
    // Night start index in NIGHT_CHOGHADIYA_CYCLE for Sun..Sat
    val NIGHT_CHOGHADIYA_START = listOf(0, 2, 4, 6, 1, 3, 5)

    // Planetary Hora sequence (Chaldean order): Sun, Venus, Mercury, Moon, Saturn, Jupiter, Mars
    val HORA_PLANETS = listOf("Surya", "Shukra", "Budha", "Chandra", "Shani", "Guru", "Mangal")
    // Starting planet index in HORA_PLANETS for Sun..Sat
    val DAY_HORA_START = listOf(0, 3, 6, 2, 5, 1, 4)

    fun karanaIndexFromHalfTithi(halfTithi: Int): Int {
        val h = ((halfTithi % 60) + 60) % 60
        return when (h) {
            0 -> 10 // Kimstughna
            57 -> 7 // Shakuni
            58 -> 8 // Chatushpada
            59 -> 9 // Naga
            else -> (h - 1) % 7 // 0..6: Bava..Vishti
        }
    }
}
