package com.example.batteryinfo.ui.tools

import android.Manifest
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.R
import com.example.batteryinfo.data.ArmeniaPlaces
import com.example.batteryinfo.data.SecureStore
import com.example.batteryinfo.ui.theme.LanguagePrefs
import com.example.batteryinfo.ui.theme.dp
import com.example.batteryinfo.ui.theme.matchWrap
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Locale
import kotlin.math.floor

// ---------------------------------------------------------------- пароли

fun ToolsActivity.showPasswordGenerator() {
    val root = content()
    val lengthLabel = TextView(this).apply {
        text = "${memory().getInt("pwd_length", 16)}"
        textSize = 18f
        setTextColor(palette.textPrimary)
    }
    val seek = SeekBar(this).apply {
        max = 24
        progress = (memory().getInt("pwd_length", 16) - 8).coerceIn(0, 24)
    }
    seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            lengthLabel.text = "${progress + 8}"
            memory().edit().putInt("pwd_length", progress + 8).apply()
        }

        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    })
    val digits = CheckBox(this).apply {
        text = getString(R.string.password_digits)
        isChecked = memory().getBoolean("pwd_digits", true)
        setTextColor(palette.textPrimary)
        setOnCheckedChangeListener { _, checked ->
            memory().edit().putBoolean("pwd_digits", checked).apply()
        }
    }
    val symbols = CheckBox(this).apply {
        text = getString(R.string.password_symbols)
        isChecked = memory().getBoolean("pwd_symbols", true)
        setTextColor(palette.textPrimary)
        setOnCheckedChangeListener { _, checked ->
            memory().edit().putBoolean("pwd_symbols", checked).apply()
        }
    }
    val result = TextView(this).apply {
        textSize = 18f
        setTextColor(palette.textPrimary)
        setTextIsSelectable(true)
        setPadding(dp(12), dp(12), dp(12), dp(12))
    }

    root.addView(lengthLabel)
    root.addView(seek)
    root.addView(digits)
    root.addView(symbols)
    root.addView(actionButton(getString(R.string.password_generate)) {
        result.text = generatePassword(seek.progress + 8, digits.isChecked, symbols.isChecked)
    })
    root.addView(result, matchWrap(bottom = 8))
    root.addView(actionButton(getString(R.string.msg_action_copy)) {
        copyText(result.text.toString())
    })

    open(getString(R.string.tool_password), root)
}

private fun generatePassword(length: Int, useDigits: Boolean, useSymbols: Boolean): String {
    val letters = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ"
    val digits = "23456789"
    val symbols = "!@#\$%&*+-=?"
    var alphabet = letters
    if (useDigits) alphabet += digits
    if (useSymbols) alphabet += symbols
    val random = SecureRandom()
    return (1..length).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
}

private fun ToolsActivity.copyText(text: String) {
    val clipboard = getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("MasterIO", text))
    Toast.makeText(this, getString(R.string.msg_copied), Toast.LENGTH_SHORT).show()
}

// ---------------------------------------------------------------- заметки

private const val NOTES_PREFS = "notes_prefs"
private const val NOTES_KEY = "notes"

fun ToolsActivity.showNotes() {
    val activity = this
    val root = content()
    val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    fun reload() {
        container.removeAllViews()
        val notes = loadNotes(activity)
        if (notes.isEmpty()) {
            container.addView(body(getString(R.string.notes_empty)))
        }
        notes.forEachIndexed { index, note ->
            container.addView(TextView(activity).apply {
                text = note
                textSize = 15f
                setTextColor(palette.textPrimary)
                setPadding(dp(16), dp(12), dp(16), dp(12))
                setOnLongClickListener {
                    AlertDialog.Builder(activity)
                        .setTitle(getString(R.string.notes_delete_title))
                        .setMessage(note.take(120))
                        .setPositiveButton(getString(R.string.delete)) { _, _ ->
                            val updated = loadNotes(activity).toMutableList()
                            updated.removeAt(index)
                            saveNotes(activity, updated)
                            reload()
                        }
                        .setNegativeButton(getString(R.string.cancel), null)
                        .show()
                    true
                }
            })
        }
    }

    root.addView(container, matchWrap(bottom = 8))
    root.addView(actionButton(getString(R.string.notes_add)) {
        val input = EditText(activity).apply {
            hint = getString(R.string.notes_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
        }
        AlertDialog.Builder(activity)
            .setTitle(getString(R.string.notes_add))
            .setView(input)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                val text = input.text.toString().trim()
                if (text.isNotEmpty()) {
                    saveNotes(activity, loadNotes(activity) + text)
                    reload()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    })

    reload()
    open(getString(R.string.tool_notes), root)
}

private fun loadNotes(activity: ToolsActivity): List<String> {
    val raw = activity.getSharedPreferences(NOTES_PREFS, Context.MODE_PRIVATE)
        .getString(NOTES_KEY, null) ?: return emptyList()
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            SecureStore.decrypt(array.optString(i))
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveNotes(activity: ToolsActivity, notes: List<String>) {
    val array = JSONArray()
    notes.forEach { array.put(SecureStore.encrypt(it)) }
    activity.getSharedPreferences(NOTES_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(NOTES_KEY, array.toString())
        .apply()
}

// ---------------------------------------------------------------- калькулятор

fun ToolsActivity.showCalculator() {
    val root = content()
    var expression = memory().getString("calc_expression", "") ?: ""

    val display = TextView(this).apply {
        text = "0"
        textSize = 34f
        setTextColor(palette.textPrimary)
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(12), dp(12), dp(4))
        setTextIsSelectable(true)
    }
    val preview = TextView(this).apply {
        text = ""
        textSize = 18f
        setTextColor(palette.textSecondary)
        gravity = Gravity.END
        setPadding(dp(12), 0, dp(12), dp(8))
    }

    val screen = card()
    screen.setPadding(dp(8), dp(8), dp(8), dp(8))
    screen.addView(display)
    screen.addView(preview)
    root.addView(screen, matchWrap(bottom = 8))

    fun render() {
        display.text = if (expression.isBlank()) "0" else expression
        preview.text = ""
        memory().edit().putString("calc_expression", expression).apply()
    }

    fun evaluate() {
        try {
            val value = Calculator.evaluate(
                expression.replace("×", "*").replace("÷", "/").replace("−", "-")
            )
            preview.text = "= ${formatNumber(value)}"
        } catch (_: Exception) {
            preview.text = getString(R.string.calc_error)
        }
    }

    val rows = listOf(
        listOf("C", "(", ")", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "⌫", "=")
    )
    rows.forEach { tokens ->
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tokens.forEach { token ->
            val isEquals = token == "="
            row.addView(Button(this).apply {
                text = token
                textSize = 18f
                setTextColor(if (isEquals) 0xFFFFFFFF.toInt() else palette.textPrimary)
                backgroundTintList = ColorStateList.valueOf(
                    if (isEquals) palette.accent else palette.surface
                )
                setOnClickListener {
                    when (token) {
                        "C" -> {
                            expression = ""
                            render()
                        }
                        "⌫" -> {
                            expression = expression.dropLast(1)
                            render()
                        }
                        "=" -> evaluate()
                        else -> {
                            expression += token
                            render()
                        }
                    }
                }
            }, LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
                topMargin = dp(4)
            })
        }
        root.addView(row)
    }

    render()
    open(getString(R.string.tool_calculator), root)
}

private fun formatNumber(value: Double): String =
    if (value == floor(value) && !value.isInfinite()) value.toLong().toString()
    else String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')

private object Calculator {
    fun evaluate(expression: String): Double {
        val parser = Parser(expression)
        val value = parser.parseExpression()
        parser.skipSpaces()
        if (!parser.atEnd()) throw IllegalArgumentException("bad expression")
        return value
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= text.length

        fun skipSpaces() {
            while (pos < text.length && text[pos].isWhitespace()) pos++
        }

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                when {
                    match('+') -> value += parseTerm()
                    match('-') -> value -= parseTerm()
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                when {
                    match('*') -> value *= parseFactor()
                    match('/') -> {
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("division by zero")
                        value /= divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            if (match('-')) return -parseFactor()
            if (match('+')) return parseFactor()
            if (match('(')) {
                val value = parseExpression()
                if (!match(')')) throw IllegalArgumentException("missing )")
                return value
            }
            skipSpaces()
            val start = pos
            while (pos < text.length && (text[pos].isDigit() || text[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("number expected")
            return text.substring(start, pos).toDouble()
        }

        private fun match(ch: Char): Boolean {
            skipSpaces()
            if (pos < text.length && text[pos] == ch) {
                pos++
                return true
            }
            return false
        }
    }
}

// ---------------------------------------------------------------- список покупок

private const val SHOPPING_PREFS = "shopping_prefs"
private const val SHOPPING_KEY = "items"

fun ToolsActivity.showShoppingList() {
    val activity = this
    val root = content()
    val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val input = EditText(this).apply {
        hint = getString(R.string.shopping_hint)
        setTextColor(palette.textPrimary)
        setHintTextColor(palette.textSecondary)
        inputType = InputType.TYPE_CLASS_TEXT
    }

    fun reload() {
        container.removeAllViews()
        val items = loadShopping(activity)
        if (items.isEmpty()) {
            container.addView(body(getString(R.string.shopping_empty)))
        }
        items.forEachIndexed { index, item ->
            container.addView(CheckBox(activity).apply {
                text = item.first
                isChecked = item.second
                setTextColor(palette.textPrimary)
                setOnCheckedChangeListener { _, checked ->
                    val updated = loadShopping(activity).toMutableList()
                    updated[index] = updated[index].first to checked
                    saveShopping(activity, updated)
                }
                setOnLongClickListener {
                    val updated = loadShopping(activity).toMutableList()
                    updated.removeAt(index)
                    saveShopping(activity, updated)
                    reload()
                    true
                }
            })
        }
    }

    root.addView(container, matchWrap(bottom = 8))
    root.addView(input, matchWrap(bottom = 8))
    root.addView(actionButton(getString(R.string.shopping_add)) {
        val text = input.text.toString().trim()
        if (text.isNotEmpty()) {
            saveShopping(activity, loadShopping(activity) + (text to false))
            input.setText("")
            reload()
        }
    })

    reload()
    open(getString(R.string.tool_shopping), root)
}

private fun loadShopping(activity: ToolsActivity): List<Pair<String, Boolean>> {
    val raw = activity.getSharedPreferences(SHOPPING_PREFS, Context.MODE_PRIVATE)
        .getString(SHOPPING_KEY, null) ?: return emptyList()
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            item.optString("t") to item.optBoolean("d")
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveShopping(activity: ToolsActivity, items: List<Pair<String, Boolean>>) {
    val array = JSONArray()
    items.forEach { (text, done) ->
        array.put(JSONObject().apply {
            put("t", text)
            put("d", done)
        })
    }
    activity.getSharedPreferences(SHOPPING_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(SHOPPING_KEY, array.toString())
        .apply()
}

// ---------------------------------------------------------------- сеть

fun ToolsActivity.showNetwork() {
    val root = content()
    val card = card()
    val connectivity = getSystemService(ConnectivityManager::class.java)
    val network = connectivity?.activeNetwork
    val capabilities = connectivity?.getNetworkCapabilities(network)

    val type = when {
        capabilities == null -> getString(R.string.network_none)
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
            getString(R.string.network_cellular)
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        else -> getString(R.string.network_other)
    }

    @Suppress("DEPRECATION")
    val wifiName = try {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val ssid = wifiManager?.connectionInfo?.ssid?.replace("\"", "")
        if (ssid.isNullOrBlank() || ssid == "<unknown ssid>") {
            getString(R.string.network_unavailable)
        } else {
            ssid
        }
    } catch (_: Exception) {
        getString(R.string.network_unavailable)
    }

    val ip = connectivity?.getLinkProperties(network)?.linkAddresses
        ?.joinToString(", ") { it.address.hostAddress ?: "" }
        ?.ifBlank { getString(R.string.network_unavailable) }
        ?: getString(R.string.network_unavailable)

    card.addView(infoRow(getString(R.string.network_type), type))
    card.addView(divider())
    card.addView(infoRow("Wi-Fi", wifiName))
    card.addView(divider())
    card.addView(infoRow("IP", ip))
    root.addView(card, matchWrap(bottom = 8))

    val output = TextView(this).apply {
        text = memory().getString("network_last", "") ?: ""
        textSize = 13f
        setTextColor(palette.textSecondary)
        setTextIsSelectable(true)
        setPadding(0, dp(8), 0, 0)
    }
    root.addView(actionButton(getString(R.string.network_ping)) { runPing(output) })
    root.addView(actionButton(getString(R.string.network_speed_test)) { runSpeedTest(output) })
    root.addView(output)
    open(getString(R.string.tool_network), root)
}

private fun ToolsActivity.runPing(output: TextView) {
    output.text = "…"
    Thread {
        val result = try {
            val process = Runtime.getRuntime().exec(arrayOf("ping", "-c", "3", "8.8.8.8"))
            val text = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            if (text.isBlank()) getString(R.string.network_ping_empty) else text
        } catch (e: Exception) {
            "${getString(R.string.network_ping_error)}: ${e.message ?: ""}"
        }
        runOnUiThread {
            output.text = result.takeLast(800)
            memory().edit().putString("network_last", result.takeLast(800)).apply()
        }
    }.start()
}

private fun ToolsActivity.runSpeedTest(output: TextView) {
    output.text = getString(R.string.network_speed_testing)
    Thread {
        var connection: HttpURLConnection? = null
        val result = try {
            val url = URL("https://speed.cloudflare.com/__down?bytes=10000000")
            val http = url.openConnection() as HttpURLConnection
            connection = http
            http.connectTimeout = 15000
            http.readTimeout = 40000
            val start = System.currentTimeMillis()
            var bytes = 0L
            http.inputStream.use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    bytes += read
                }
            }
            val seconds = (System.currentTimeMillis() - start) / 1000.0
            if (seconds <= 0) {
                getString(R.string.network_speed_error)
            } else {
                val mbps = bytes * 8 / 1_000_000.0 / seconds
                String.format(Locale.US, "%.1f Mbps", mbps)
            }
        } catch (e: Exception) {
            "${getString(R.string.network_speed_error)}: ${e.message ?: ""}"
        } finally {
            connection?.disconnect()
        }
        runOnUiThread {
            output.text = result
            memory().edit().putString("network_last", result).apply()
        }
    }.start()
}

// ---------------------------------------------------------------- погода

fun ToolsActivity.showWeather() {
    val root = content()

    val cityView = TextView(this).apply {
        text = "…"
        textSize = 20f
        setTextColor(palette.textPrimary)
    }
    val temperatureView = TextView(this).apply {
        text = "…"
        textSize = 56f
        setTextColor(palette.textPrimary)
    }
    val emojiView = TextView(this).apply { textSize = 38f }
    val descriptionView = TextView(this).apply {
        textSize = 15f
        setTextColor(palette.textSecondary)
    }
    val detailsView = TextView(this).apply {
        textSize = 14f
        setTextColor(palette.textSecondary)
        setPadding(0, dp(10), 0, 0)
    }
    val noteView = TextView(this).apply {
        textSize = 12f
        setTextColor(palette.textSecondary)
        setPadding(0, dp(8), 0, 0)
    }
    val views = WeatherViews(
        cityView,
        temperatureView,
        emojiView,
        descriptionView,
        detailsView,
        noteView
    )

    val card = card()
    card.setPadding(dp(20), dp(20), dp(20), dp(20))
    card.addView(cityView)
    card.addView(LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(temperatureView)
        addView(emojiView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(12) })
    })
    card.addView(descriptionView)
    card.addView(detailsView)
    card.addView(noteView)
    root.addView(card, matchWrap(bottom = 8))

    val city = EditText(this).apply {
        hint = getString(R.string.weather_city_hint)
        setTextColor(palette.textPrimary)
        setHintTextColor(palette.textSecondary)
        inputType = InputType.TYPE_CLASS_TEXT
    }
    root.addView(city)
    root.addView(actionButton(getString(R.string.weather_check)) {
        searchWeather(city.text.toString().trim(), views)
    })
    root.addView(actionButton(getString(R.string.weather_my_location)) {
        weatherByLocation(views)
    })

    loadWeatherCache(this)?.let { cache ->
        cityView.text = cache.city
        temperatureView.text = cache.temperature
        emojiView.text = cache.emoji
        descriptionView.text = cache.description
        detailsView.text = cache.details
    }

    open(getString(R.string.tool_weather), root)

    // Сразу показываем последнее место или определяем геопозицию.
    if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    ) {
        weatherByLocation(views)
    } else {
        lastPlace(this)?.let { (lat, lon, name) ->
            Thread { fetchWeather(lat, lon, name, views) }.start()
        }
    }
}

private class WeatherViews(
    val city: TextView,
    val temperature: TextView,
    val emoji: TextView,
    val description: TextView,
    val details: TextView,
    val note: TextView
)

private data class WeatherCache(
    val city: String,
    val temperature: String,
    val emoji: String,
    val description: String,
    val details: String
)

private fun ToolsActivity.memory(): android.content.SharedPreferences =
    getSharedPreferences("tools_memory", Context.MODE_PRIVATE)

private fun saveWeatherCache(activity: ToolsActivity, cache: WeatherCache) {
    activity.memory().edit()
        .putString("weather_city", cache.city)
        .putString("weather_temp", cache.temperature)
        .putString("weather_emoji", cache.emoji)
        .putString("weather_desc", cache.description)
        .putString("weather_details", cache.details)
        .putLong("weather_time", System.currentTimeMillis())
        .apply()
}

private fun loadWeatherCache(activity: ToolsActivity): WeatherCache? {
    val prefs = activity.memory()
    val city = prefs.getString("weather_city", null) ?: return null
    return WeatherCache(
        city = city,
        temperature = prefs.getString("weather_temp", "") ?: "",
        emoji = prefs.getString("weather_emoji", "") ?: "",
        description = prefs.getString("weather_desc", "") ?: "",
        details = prefs.getString("weather_details", "") ?: ""
    )
}

private fun ToolsActivity.searchWeather(query: String, views: WeatherViews) {
    if (query.isBlank()) return
    views.city.text = "…"
    views.note.text = ""

    val known = ArmeniaPlaces.find(query)
    if (known != null) {
        val name = ArmeniaPlaces.displayName(known, LanguagePrefs.get(this))
        Thread { fetchWeather(known.latitude, known.longitude, name, views) }.start()
        return
    }

    Thread {
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val geo = readJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1")
            val place = geo.optJSONArray("results")?.optJSONObject(0)
            if (place == null) {
                fallbackWeather(views, getString(R.string.weather_not_found))
            } else {
                fetchWeather(
                    place.optDouble("latitude"),
                    place.optDouble("longitude"),
                    place.optString("name"),
                    views
                )
            }
        } catch (_: Exception) {
            fallbackWeather(views, getString(R.string.weather_error))
        }
    }.start()
}

private fun ToolsActivity.weatherByLocation(views: WeatherViews) {
    if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        requestPermissions(
            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION),
            ToolsActivity.REQUEST_LOCATION
        )
        return
    }

    val locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (locationManager == null) {
        fallbackWeather(views, getString(R.string.weather_location_unavailable))
        return
    }
    views.city.text = "…"
    views.note.text = ""

    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            locationManager.getCurrentLocation(
                LocationManager.NETWORK_PROVIDER,
                null,
                mainExecutor
            ) { location ->
                if (location == null) {
                    fallbackWeather(views, getString(R.string.weather_location_unavailable))
                } else {
                    Thread {
                        fetchWeather(
                            location.latitude,
                            location.longitude,
                            getString(R.string.weather_my_location),
                            views
                        )
                    }.start()
                }
            }
        } else {
            val last = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            if (last == null) {
                fallbackWeather(views, getString(R.string.weather_location_unavailable))
            } else {
                Thread {
                    fetchWeather(
                        last.latitude,
                        last.longitude,
                        getString(R.string.weather_my_location),
                        views
                    )
                }.start()
            }
        }
    } catch (_: Exception) {
        fallbackWeather(views, getString(R.string.weather_location_unavailable))
    }
}

private fun ToolsActivity.fetchWeather(
    lat: Double,
    lon: Double,
    name: String,
    views: WeatherViews,
    note: String? = null
) {
    try {
        val weather = readJson(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
        )
        val current = weather.optJSONObject("current")
        runOnUiThread {
            if (current == null) {
                views.description.text = getString(R.string.weather_error)
                views.note.text = note.orEmpty()
                return@runOnUiThread
            }
            val code = current.optInt("weather_code")
            views.city.text = name
            views.temperature.text =
                String.format(Locale.US, "%.0f°", current.optDouble("temperature_2m"))
            views.emoji.text = weatherEmoji(code)
            views.description.text = weatherDescription(code)
            views.details.text = getString(
                R.string.weather_details,
                current.optInt("relative_humidity_2m"),
                current.optDouble("wind_speed_10m")
            )
            views.note.text = note.orEmpty()
            saveWeatherCache(
                this,
                WeatherCache(
                    name,
                    views.temperature.text.toString(),
                    views.emoji.text.toString(),
                    views.description.text.toString(),
                    views.details.text.toString()
                )
            )
        }
        if (note == null) saveLastPlace(this, lat, lon, name)
    } catch (_: Exception) {
        runOnUiThread {
            views.description.text = getString(R.string.weather_error)
            views.note.text = note.orEmpty()
        }
    }
}

private fun ToolsActivity.fallbackWeather(views: WeatherViews, note: String) {
    val saved = lastPlace(this)
    val lat = saved?.first ?: 40.1772
    val lon = saved?.second ?: 44.5035
    val name = saved?.third ?: getString(R.string.weather_default_city)
    Thread {
        fetchWeather(lat, lon, name, views, note)
    }.start()
}

private fun lastPlace(activity: ToolsActivity): Triple<Double, Double, String>? {
    val prefs = activity.getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
    val lat = prefs.getString("lat", null)?.toDoubleOrNull() ?: return null
    val lon = prefs.getString("lon", null)?.toDoubleOrNull() ?: return null
    val name = prefs.getString("name", null) ?: return null
    return Triple(lat, lon, name)
}

private fun saveLastPlace(activity: ToolsActivity, lat: Double, lon: Double, name: String) {
    activity.getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("lat", lat.toString())
        .putString("lon", lon.toString())
        .putString("name", name)
        .apply()
}

private fun readJson(url: String): JSONObject {
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
    } finally {
        connection.disconnect()
    }
}

private fun ToolsActivity.weatherDescription(code: Int): String = when (code) {
    0 -> getString(R.string.weather_clear)
    1, 2, 3 -> getString(R.string.weather_clouds)
    45, 48 -> getString(R.string.weather_fog)
    in 51..67, in 80..82 -> getString(R.string.weather_rain)
    in 71..77, 85, 86 -> getString(R.string.weather_snow)
    in 95..99 -> getString(R.string.weather_storm)
    else -> getString(R.string.weather_unknown)
}

private fun weatherEmoji(code: Int): String = when (code) {
    0 -> "☀️"
    1, 2 -> "🌤️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    in 51..67, in 80..82 -> "🌧️"
    in 71..77, 85, 86 -> "❄️"
    in 95..99 -> "⛈️"
    else -> "🌡️"
}
