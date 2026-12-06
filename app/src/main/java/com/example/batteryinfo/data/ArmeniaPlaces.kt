package com.example.batteryinfo.data

/**
 * Известные места Армении с координатами.
 * Нужны, потому что геокодинг Open-Meteo не понимает кириллицу и армянский.
 */
object ArmeniaPlaces {
    data class Place(
        val latitude: Double,
        val longitude: Double,
        val aliases: List<String>,
        val nameRu: String,
        val nameEn: String,
        val nameHy: String
    )

    private val all: List<Place> = listOf(
        Place(
            41.164, 44.279,
            listOf("михайловка", "mikhaylovka", "mikhayelovka", "միխայելովկա", "միխայիլովկա"),
            "Михайловка", "Mikhayelovka", "Միխայելովկա"
        ),
        Place(
            41.1205, 44.2819,
            listOf("ташир", "tashir", "տաշիր"),
            "Ташир", "Tashir", "Տաշիր"
        ),
        Place(
            40.8128, 44.4883,
            listOf("ванадзор", "vanadzor", "վանաձոր", "кировакан", "kirovakan"),
            "Ванадзор", "Vanadzor", "Վանաձոր"
        ),
        Place(
            41.0099, 44.3857,
            listOf("степанаван", "stepanavan", "ստեփանավան"),
            "Степанаван", "Stepanavan", "Ստեփանավան"
        ),
        Place(
            40.8322, 44.2711,
            listOf("спитак", "spitak", "սպիտակ"),
            "Спитак", "Spitak", "Սպիտակ"
        ),
        Place(
            40.1772, 44.5035,
            listOf("ереван", "yerevan", "երևան", "երեւան"),
            "Ереван", "Yerevan", "Երևան"
        ),
        Place(
            40.7894, 43.8475,
            listOf("гюмри", "gyumri", "գյումրի", "ленинакан", "leninakan"),
            "Гюмри", "Gyumri", "Գյումրի"
        ),
        Place(
            40.1656, 44.2987,
            listOf("вагаршапат", "vagharshapat", "վաղարշապատ", "эчмиадзин", "ejmiatsin", "էջմիածին"),
            "Вагаршапат", "Vagharshapat", "Վաղարշապատ"
        ),
        Place(
            40.2739, 44.6273,
            listOf("абовян", "abovyan", "աբովյան"),
            "Абовян", "Abovyan", "Աբովյան"
        ),
        Place(
            40.5489, 44.9536,
            listOf("севан", "sevan", "սևան", "սեւան"),
            "Севан", "Sevan", "Սևան"
        ),
        Place(
            40.7408, 44.8636,
            listOf("дилижан", "dilijan", "դիլիջան"),
            "Дилижан", "Dilijan", "Դիլիջան"
        ),
        Place(
            40.8765, 45.1485,
            listOf("иджеван", "ijevan", "իջևան", "իջեւան"),
            "Иджеван", "Ijevan", "Իջևան"
        ),
        Place(
            39.2075, 46.4058,
            listOf("капан", "kapan", "կապան"),
            "Капан", "Kapan", "Կապան"
        ),
        Place(
            39.5129, 46.3382,
            listOf("горис", "goris", "գորիս"),
            "Горис", "Goris", "Գորիս"
        ),
        Place(
            40.501, 44.754,
            listOf("раздан", "razdan", "հրազդան", "hrzdan"),
            "Раздан", "Razdan", "Հրազդան"
        ),
        Place(
            40.298, 44.361,
            listOf("аштарак", "ashtarak", "աշտարակ"),
            "Аштарак", "Ashtarak", "Աշտարակ"
        ),
        Place(
            40.3539, 45.126,
            listOf("гавар", "gavar", "գավառ"),
            "Гавар", "Gavar", "Գավառ"
        ),
        Place(
            40.1545, 44.038,
            listOf("армавир", "armavir", "արմավիր"),
            "Армавир", "Armavir", "Արմավիր"
        )
    )

    fun find(query: String): Place? {
        val normalized = normalize(query)
        if (normalized.isBlank()) return null
        return all.firstOrNull { place ->
            place.aliases.any { alias ->
                normalized == alias ||
                        normalized.startsWith("$alias ") ||
                        normalized.contains(" $alias")
            }
        }
    }

    fun displayName(place: Place, language: String): String = when (language) {
        "en" -> place.nameEn
        "hy" -> place.nameHy
        else -> place.nameRu
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace("ё", "е")
            .replace(Regex("[\\p{Punct}«»„“”…։]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
