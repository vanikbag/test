package com.example.batteryinfo.update

/**
 * Сравнение версий вида 0.0.1 / 0.0.1-beta.2 / 1.10.0:
 * числовые части по порядку, затем релиз новее беты с той же базой,
 * затем суффиксы посегментно (beta.2 > beta.1).
 */
object Version {

    /** true, если [remote] новее [current]. */
    fun isNewer(remote: String, current: String): Boolean {
        val remoteParts = split(remote)
        val currentParts = split(current)
        // Сброс схемы версий (1.x → 0.0.x): новая линейка 0.x всегда новее
        // старой 1.x, иначе установки 1.10.0 никогда не получат 0.0.x.
        val remoteMajor = remoteParts.first.getOrElse(0) { 0 }
        val currentMajor = currentParts.first.getOrElse(0) { 0 }
        if (remoteMajor == 0 && currentMajor > 0) return true
        if (currentMajor == 0 && remoteMajor > 0) return false

        val size = maxOf(remoteParts.first.size, currentParts.first.size)
        for (i in 0 until size) {
            val remotePart = remoteParts.first.getOrElse(i) { 0 }
            val currentPart = currentParts.first.getOrElse(i) { 0 }
            if (remotePart != currentPart) return remotePart > currentPart
        }

        // Базовые версии равны: релиз (без суффикса) новее беты.
        val remoteSuffix = remoteParts.second
        val currentSuffix = currentParts.second
        if (remoteSuffix == currentSuffix) return false
        if (remoteSuffix.isEmpty()) return true
        if (currentSuffix.isEmpty()) return false

        // Суффиксы сравниваем посегментно: beta.10 > beta.2 (не строкой).
        val remoteSeg = remoteSuffix.split(".")
        val currentSeg = currentSuffix.split(".")
        val segSize = maxOf(remoteSeg.size, currentSeg.size)
        for (i in 0 until segSize) {
            val r = remoteSeg.getOrNull(i) ?: return false
            val c = currentSeg.getOrNull(i) ?: return true
            val rn = r.toIntOrNull()
            val cn = c.toIntOrNull()
            val cmp = if (rn != null && cn != null) rn.compareTo(cn) else r.compareTo(c)
            if (cmp != 0) return cmp > 0
        }
        return false
    }

    /** 1 — [a] новее, -1 — [b] новее, 0 — версии равны. */
    fun compare(a: String, b: String): Int = when {
        isNewer(a, b) -> 1
        isNewer(b, a) -> -1
        else -> 0
    }

    private fun split(version: String): Pair<List<Int>, String> {
        val cleaned = version.trim().removePrefix("v")
        val suffixIndex = cleaned.indexOf('-')
        val (numbers, suffix) = if (suffixIndex >= 0) {
            cleaned.substring(0, suffixIndex) to cleaned.substring(suffixIndex + 1)
        } else {
            cleaned to ""
        }
        return numbers.split(".").map { it.toIntOrNull() ?: 0 } to suffix
    }
}
