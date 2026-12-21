package com.dosayim.app.utils

import com.dosayim.app.data.entity.CustomerDataEntity
import java.io.BufferedReader

// The original customer list is a UTF-8 CSV with a fixed nine-column header.
internal fun customerCsv(reader: BufferedReader): ExcelImporter.CustomerImportResult {
    val header = reader.readLine().orEmpty().removePrefix("\uFEFF")
    val delimiter = if (';' in header) ';' else ','
    require(header.split(delimiter).map { it.trim().trim('"') } ==
        listOf("kategori", "urunAdi", "marka", "model", "seriNo", "barkod", "adet", "lokasyonNo", "zimmet")) {
        "Müşteri CSV başlığı geçersiz."
    }
    val items = mutableListOf<CustomerDataEntity>()
    val errors = mutableListOf<String>()
    reader.lineSequence().forEachIndexed { index, line ->
        if (line.isBlank()) return@forEachIndexed
        val cells = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i++]
            when {
                c == '"' && quoted && line.getOrNull(i) == '"' -> { field.append(c); i++ }
                c == '"' -> quoted = !quoted
                !quoted && c == delimiter -> { cells.add(field.toString().trim()); field.clear() }
                else -> field.append(c)
            }
        }
        cells.add(field.toString().trim())
        if (quoted || cells.size != 9 || (cells[1].isBlank() && cells[5].isBlank() && cells[4].isBlank())) {
            errors.add("Geçersiz satır: ${index + 2}")
        } else {
            items.add(CustomerDataEntity(kategori = cells[0], urunAdi = cells[1], marka = cells[2],
                model = cells[3], seriNo = cells[4], barkod = cells[5],
                adet = cells[6].toIntOrNull()?.coerceAtLeast(1) ?: 1, lokasyonNo = cells[7], zimmet = cells[8]))
        }
    }
    return ExcelImporter.CustomerImportResult(items, errors)
}
