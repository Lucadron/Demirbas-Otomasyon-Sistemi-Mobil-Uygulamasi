package com.dosayim.app.data.entity

import java.util.Locale

private val turkish = Locale.forLanguageTag("tr-TR")
fun String.caps() = uppercase(turkish)

// Display the original separators but compare compact codes, including old mixed-case rows.
fun String.codeKey() = caps().replace('İ', 'I').filterNot { it.isWhitespace() || it == '-' }

fun ItemEntity.capitalized() = copy(
    kategori = kategori.caps(), urunAdi = urunAdi.caps(), marka = marka.caps(),
    model = model.caps(), seriNo = seriNo.trim().caps(), lokasyonNo = lokasyonNo.caps(),
    sayimNotu = sayimNotu?.caps(), aciklama = aciklama?.caps(), zimmet = zimmet?.caps()
)

fun CustomerDataEntity.capitalized() = copy(
    kategori = kategori.caps(), urunAdi = urunAdi.caps(), marka = marka.caps(),
    model = model.caps(), seriNo = seriNo.trim().caps(), lokasyonNo = lokasyonNo.caps(),
    barkod = barkod.trim().caps(), zimmet = zimmet.caps(), cariKod = cariKod.trim().caps()
)

fun ItemEntity.matchingFields(input: String): List<String> {
    val query = input.trim()
    if (query.isEmpty()) return emptyList()
    val key = query.codeKey()
    return buildList {
        fun field(name: String, value: String?, code: Boolean = false) {
            if (value.isNullOrBlank()) return
            if (value.contains(query, ignoreCase = true) ||
                (code && key.isNotEmpty() && value.codeKey().contains(key))) add(name)
        }
        field("PLAKA", seriNo, true)
        field("BARKOD", barkod.toString())
        field("ÜRÜN ADI", urunAdi)
        field("KATEGORİ", kategori)
        field("MARKA", marka)
        field("MODEL", model)
        field("LOKASYON", lokasyonNo)
        field("ZİMMET", zimmet)
        field("ADET", adet.toString())
        field("SAYIM NOTU", sayimNotu)
        field("AÇIKLAMA", aciklama)
    }
}

fun CustomerDataEntity.matches(input: String): Boolean {
    val query = input.trim()
    val key = query.codeKey()
    return query.isBlank() || (key.isNotEmpty() &&
        (barkod.codeKey().contains(key) || seriNo.codeKey().contains(key))) ||
        listOf(kategori, urunAdi, marka, model, lokasyonNo, zimmet, cariKod, adet.toString())
            .any { it.contains(query, ignoreCase = true) }
}

class PlateIndex(items: List<ItemEntity>, customers: List<CustomerDataEntity>) {
    private val inventory = items.filter { it.seriNo.isNotBlank() }.groupBy { it.seriNo.codeKey() }
    private val barcodes = items.groupBy { it.barkod }
    private val byBarcode = customers.filter { it.barkod.isNotBlank() }.groupBy { it.barkod.codeKey() }
    private val bySerial = customers.filter { it.seriNo.isNotBlank() }.groupBy { it.seriNo.codeKey() }

    fun inventoryMatch(key: String, exclude: Int) =
        inventory[key]?.firstOrNull { it.id != exclude && key.isNotEmpty() }

    fun barcodeUsed(code: Long, exclude: Int) =
        code > 0 && barcodes[code].orEmpty().any { it.id != exclude }

    fun firstUsedBarcode(range: LongRange): Long? = range.firstOrNull { barcodeUsed(it, 0) }

    fun customers(key: String): List<CustomerDataEntity> =
        if (key.isEmpty()) emptyList() else byBarcode[key] ?: bySerial[key].orEmpty()
}

/** Re-importing a customer file may fill an empty account code, but never replace an existing one. */
fun customerChanges(existing: List<CustomerDataEntity>, input: List<CustomerDataEntity>): List<CustomerDataEntity> {
    val known = existing.map { it.capitalized() }
    val seen = known.mapTo(mutableSetOf()) { it.copy(id = 0) }
    val missing = known.filter { it.cariKod.isBlank() }.groupBy { it.copy(id = 0) }
    val rows = input.map { it.capitalized().copy(id = 0) }.distinct()
    val withCodes = rows.filter { it.cariKod.isNotBlank() }.groupBy { it.copy(cariKod = "") }
    return rows.mapNotNull { row ->
        if (row in seen) return@mapNotNull null
        val identity = row.copy(cariKod = "")
        val previous = missing[identity]?.singleOrNull()
        if (previous != null && withCodes[identity]?.size == 1 &&
            (row.barkod.isNotBlank() || row.seriNo.isNotBlank())) row.copy(id = previous.id)
        else row
    }
}
