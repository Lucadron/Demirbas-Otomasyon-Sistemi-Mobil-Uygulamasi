package com.dosayim.app.utils

import android.content.Context
import android.net.Uri
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.entity.CustomerDataEntity
import com.dosayim.app.data.entity.KategoriEntity
import com.dosayim.app.data.entity.LokasyonEntity
import com.dosayim.app.data.entity.SayimKayitEntity
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.io.InputStream
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import java.math.BigDecimal

internal fun Cell.recordValue(): String {
    val type = if (cellType == CellType.FORMULA) cachedFormulaResultType else cellType
    return when (type) {
        CellType.NUMERIC -> {
            val number = BigDecimal.valueOf(numericCellValue).stripTrailingZeros().toPlainString()
            val format = cellStyle.dataFormatString.orEmpty()
            if (format.matches(Regex("0{2,64}")) && number.all { it.isDigit() })
                number.padStart(format.length, '0') else number
        }
        CellType.STRING -> stringCellValue
        CellType.BOOLEAN -> booleanCellValue.toString()
        else -> ""
    }
}


object ExcelImporter {

    /**
     * Excel şablon oluşturur ve internal storage'a kaydeder
     * @return Şablon dosyasının URI'si
     */
    fun createTemplate(context: Context): Uri? {
        return try {
            val workbook = org.apache.poi.xssf.usermodel.XSSFWorkbook()
            val sheet = workbook.createSheet("Demirbaşlar")

            // Başlık satırı
            val headerRow = sheet.createRow(0)
            val headers = listOf(
                "Kategori",
                "Ürün Adı *",
                "Marka",
                "Model",
                "Seri No",
                "Barkod *",
                "Adet",
                "Lokasyon No *",
                "Sayım Notu",
                "Açıklama"
            )

            // Header stil
            val headerStyle = workbook.createCellStyle()
            val headerFont = workbook.createFont()
            headerFont.bold = true
            headerFont.fontHeightInPoints = 12
            headerStyle.setFont(headerFont)
            headerStyle.fillForegroundColor = org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.index
            headerStyle.fillPattern = org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND

            headers.forEachIndexed { index, header ->
                val cell = headerRow.createCell(index)
                cell.setCellValue(header)
                cell.cellStyle = headerStyle
                sheet.setColumnWidth(index, 4000)
            }

            // Örnek veri satırı
            val exampleRow = sheet.createRow(1)
            val exampleData = listOf(
                "Bilgisayar",
                "Dell Laptop",
                "Dell",
                "Latitude 5520",
                "SN123456",
                "1234567890",
                "1",
                "A-101",
                "Yeni alındı",
                "15.6 inch ekran"
            )

            exampleData.forEachIndexed { index, data ->
                exampleRow.createCell(index).setCellValue(data)
            }

            // Dosyayı kaydet
            val fileName = "demirbaslar_sablon_${System.currentTimeMillis()}.xlsx"
            val file = java.io.File(context.getExternalFilesDir(null), fileName)

            val fileOut = java.io.FileOutputStream(file)
            workbook.write(fileOut)
            fileOut.close()
            workbook.close()

            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Excel dosyasından demirbaşları okur
     * @param context Android context
     * @param uri Excel dosyasının URI'si
     * @return İçe aktarılan ItemEntity listesi
     */
    fun importFromExcel(context: Context, uri: Uri): ImportResult {
        return try {
            val stream = context.contentResolver.openInputStream(uri)?.buffered()
                ?: return ImportResult(emptyList(), listOf("Dosya açılamadı"))
            stream.use {
                stream.mark(2)
                val xlsx = stream.read() == 0x50 && stream.read() == 0x4b
                stream.reset()
                val rows = if (xlsx) CustomerWorkbook.readRows(stream) else {
                    WorkbookFactory.create(stream).use { book ->
                        book.getSheetAt(0).map { row -> row.associate { it.columnIndex to it.recordValue() } }
                    }
                }
                parseInventory(rows)
            }
        } catch (e: Exception) {
            ImportResult(emptyList(), listOf("Excel okuma hatası: ${e.message}"))
        }
    }

    internal fun parseInventory(rows: List<Map<Int, String>>): ImportResult {
        val imported = mutableListOf<ItemEntity>()
        val errors = mutableListOf<String>()
        val header = rows.firstOrNull() ?: return ImportResult(emptyList(), listOf("Dosya boş"))
        fun label(text: String) = text.uppercase(java.util.Locale.ROOT)
            .replace('İ', 'I').replace('Ü', 'U').replace('Ş', 'S').replace('Ö', 'O')
            .replace('Ç', 'C').replace('Ğ', 'G').filter { it.isLetterOrDigit() }
        val columns = header.entries.associate { label(it.value) to it.key }
        require("BARKOD" in columns && "URUNADI" in columns && "LOKASYONNO" in columns) {
            "Dosyada Ürün Adı, Barkod ve Lokasyon No sütunları bulunmalıdır."
        }
        for ((n, row) in rows.withIndex()) {
            if (n == 0 || row.values.all { it.isBlank() }) continue
            fun field(key: String) = columns[key]?.let { row[it] }?.trim().orEmpty()
            val barcode = CustomerWorkbook.code(field("BARKOD")).toLongOrNull()
            val name = field("URUNADI")
            val location = field("LOKASYONNO")
            if (barcode == null || barcode <= 0 || name.isBlank() || location.isBlank()) {
                errors.add("Satır ${n + 1}: Ürün adı, barkod veya lokasyon geçersiz.")
                continue
            }
            val timestamp = runCatching { java.time.Instant.parse(field("KAYITTARIHI")).toEpochMilli() }
                .getOrNull() ?: System.currentTimeMillis()
            imported.add(ItemEntity(
                kategori = field("KATEGORI"), urunAdi = name, marka = field("MARKA"), model = field("MODEL"),
                seriNo = field("SERINO").ifBlank { field("PLAKA") }, barkod = barcode,
                adet = field("ADET").toIntOrNull()?.coerceAtLeast(1) ?: 1, lokasyonNo = location,
                sayimNotu = field("SAYIMNOTU").ifBlank { null }, aciklama = field("ACIKLAMA").ifBlank { null },
                zimmet = field("ZIMMET").ifBlank { null }, kayitTarihi = timestamp,
                // A path from another installation cannot grant access to a photo.
                resimDosyaYolu = ""
            ))
        }
        return ImportResult(imported, errors)
    }

    data class ImportResult(
        val items: List<ItemEntity>,
        val errors: List<String>
    )

    /**
     * Excel dosyasından kategorileri okur.
     * Beklenen sütunlar: [Kategori No], Kategori Adı.
     * Tek sütunlu dosyalarda ilk sütun Kategori Adı olarak kabul edilir.
     */
    fun importKategorilerFromExcel(context: Context, uri: Uri): KategoriImportResult {
        var inputStream: InputStream? = null
        val imported = mutableListOf<KategoriEntity>()
        val errors = mutableListOf<String>()

        try {
            inputStream = context.contentResolver.openInputStream(uri)
                ?: return KategoriImportResult(emptyList(), listOf("Dosya açılamadı"))

            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)

            for (i in 1..sheet.lastRowNum) {
                val row = sheet.getRow(i) ?: continue
                try {
                    // İki sütunlu dosyada ad 2. sütundadır; tek sütunlu dosyada 1. sütun.
                    val col1 = row.getCell(1)?.recordValue()?.trim() ?: ""
                    val col0 = row.getCell(0)?.recordValue()?.trim() ?: ""
                    val kategoriAdi = if (col1.isNotBlank()) col1 else col0

                    if (kategoriAdi.isBlank()) continue

                    imported.add(KategoriEntity(kategoriAdi = kategoriAdi))
                } catch (e: Exception) {
                    errors.add("Satır ${i + 1}: ${e.message}")
                }
            }

            workbook.close()
        } catch (e: Exception) {
            e.printStackTrace()
            errors.add("Excel okuma hatası: ${e.message}")
        } finally {
            inputStream?.close()
        }

        return KategoriImportResult(imported, errors)
    }

    /**
     * Excel dosyasından lokasyonları okur.
     * Beklenen sütunlar: Lokasyon No, Organizasyon, Firma, Kat, Lokasyon Adı.
     */
    fun importLokasyonlarFromExcel(context: Context, uri: Uri): LokasyonImportResult {
        var inputStream: InputStream? = null
        val imported = mutableListOf<LokasyonEntity>()
        val errors = mutableListOf<String>()

        try {
            inputStream = context.contentResolver.openInputStream(uri)
                ?: return LokasyonImportResult(emptyList(), listOf("Dosya açılamadı"))

            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)

            for (i in 1..sheet.lastRowNum) {
                val row = sheet.getRow(i) ?: continue
                try {
                    val lokasyonNo = row.getCell(0)?.recordValue()?.trim() ?: ""
                    val organizasyon = row.getCell(1)?.recordValue()?.trim() ?: ""
                    val firma = row.getCell(2)?.recordValue()?.trim() ?: ""
                    val kat = row.getCell(3)?.recordValue()?.trim() ?: ""
                    val lokasyonAdi = row.getCell(4)?.recordValue()?.trim() ?: ""

                    // Tamamen boş satırları atla
                    if (lokasyonNo.isBlank() && organizasyon.isBlank() && firma.isBlank() &&
                        kat.isBlank() && lokasyonAdi.isBlank()
                    ) {
                        continue
                    }

                    if (lokasyonNo.isBlank()) {
                        errors.add("Satır ${i + 1}: Lokasyon No boş olamaz")
                        continue
                    }

                    imported.add(
                        LokasyonEntity(
                            lokasyonNo = lokasyonNo,
                            organizasyon = organizasyon,
                            firma = firma,
                            kat = kat,
                            lokasyonAdi = lokasyonAdi.ifBlank { lokasyonNo }
                        )
                    )
                } catch (e: Exception) {
                    errors.add("Satır ${i + 1}: ${e.message}")
                }
            }

            workbook.close()
        } catch (e: Exception) {
            e.printStackTrace()
            errors.add("Excel okuma hatası: ${e.message}")
        } finally {
            inputStream?.close()
        }

        return LokasyonImportResult(imported, errors)
    }

    data class KategoriImportResult(
        val items: List<KategoriEntity>,
        val errors: List<String>
    )

    data class LokasyonImportResult(
        val items: List<LokasyonEntity>,
        val errors: List<String>
    )

    /**
     * Excel dosyasından "Müşteri Verileri" kayıtlarını okur.
     * Başlıklarla eşlenen müşteri Excel dosyalarını ve eski müşteri CSV dosyasını destekler.
     */
    fun importCustomerDataFromExcel(context: Context, uri: Uri): CustomerImportResult {
        var inputStream: InputStream? = null
        val imported = mutableListOf<CustomerDataEntity>()
        val errors = mutableListOf<String>()

        try {
            inputStream = context.contentResolver.openInputStream(uri)
                ?: return CustomerImportResult(emptyList(), listOf("Dosya açılamadı"))

            val stream = inputStream.buffered()
            stream.mark(4)
            val firstByte = stream.read()
            val secondByte = stream.read()
            stream.reset()
            if (!(firstByte == 0x50 && secondByte == 0x4b) && firstByte != 0xd0) {
                return stream.bufferedReader(Charsets.UTF_8).use { customerCsv(it) }
            }
            if (firstByte == 0x50) {
                return CustomerWorkbook.read(stream)
            }
            WorkbookFactory.create(stream).use { workbook ->
                val sheet = workbook.getSheetAt(0)
                val rows = sheet.asSequence().map { row ->
                    row.associate { it.columnIndex to it.recordValue() }
                }
                return CustomerWorkbook.parse(rows)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            errors.add("Excel okuma hatası: ${e.message}")
        } finally {
            inputStream?.close()
        }

        return CustomerImportResult(imported, errors)
    }

    data class CustomerImportResult(
        val items: List<CustomerDataEntity>,
        val errors: List<String>
    )

    /**
     * Excel dosyasından "Sayım ve Kontrol" kayıtlarını okur.
     * Beklenen sütunlar: Barkod, Kategori, Ürün Adı, Marka, Model, Seri No,
     * Lokasyon Barkodu, Zimmet, Sayım Notu.
     *
     * Başlık satırı okunarak sütunlar ada göre eşlenir; başlık bulunamazsa
     * uygulama içi dışa aktarma formatındaki sıralı sütunlar kullanılır.
     * Zorunlu alan yalnızca Barkod'dur.
     */
    fun importSayimFromExcel(context: Context, uri: Uri): SayimImportResult {
        var inputStream: InputStream? = null
        val imported = mutableListOf<SayimKayitEntity>()
        val errors = mutableListOf<String>()

        try {
            inputStream = context.contentResolver.openInputStream(uri)
                ?: return SayimImportResult(emptyList(), listOf("Dosya açılamadı"))

            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)

            val headerRow = sheet.getRow(sheet.firstRowNum)
            val colIndex = resolveSayimColumns(headerRow)

            for (i in (sheet.firstRowNum + 1)..sheet.lastRowNum) {
                val row = sheet.getRow(i) ?: continue
                try {
                    fun cell(key: String): String {
                        val idx = colIndex[key] ?: return ""
                        return row.getCell(idx)?.recordValue()?.trim()?.replace(Regex("\\s+"), " ") ?: ""
                    }

                    val barkod = cell("barkod")
                    val kategori = cell("kategori")
                    val urunAdi = cell("urunAdi")
                    val marka = cell("marka")
                    val model = cell("model")
                    val seriNo = cell("seriNo")
                    val lokasyonBarkodu = cell("lokasyonBarkodu")
                    val zimmet = cell("zimmet")
                    val sayimNotu = cell("sayimNotu")

                    // Tamamen boş satırları atla
                    if (barkod.isBlank() && kategori.isBlank() && urunAdi.isBlank() &&
                        marka.isBlank() && model.isBlank() && seriNo.isBlank() &&
                        lokasyonBarkodu.isBlank() && zimmet.isBlank() && sayimNotu.isBlank()
                    ) {
                        continue
                    }

                    if (barkod.isBlank()) {
                        errors.add("Satır ${i + 1}: Barkod boş olamaz")
                        continue
                    }

                    imported.add(
                        SayimKayitEntity(
                            barkod = barkod,
                            kategori = kategori,
                            urunAdi = urunAdi,
                            marka = marka,
                            model = model,
                            seriNo = seriNo,
                            lokasyonBarkodu = lokasyonBarkodu,
                            zimmet = zimmet,
                            sayimNotu = sayimNotu
                        )
                    )
                } catch (e: Exception) {
                    errors.add("Satır ${i + 1}: ${e.message}")
                }
            }

            workbook.close()
        } catch (e: Exception) {
            e.printStackTrace()
            errors.add("Excel okuma hatası: ${e.message}")
        } finally {
            inputStream?.close()
        }

        return SayimImportResult(imported, errors)
    }

    /**
     * Başlık satırındaki metinlere göre sayım kaydı sütun indekslerini eşler.
     * Başlık bulunamazsa uygulama dışa aktarma formatındaki sıralı düzen varsayılır.
     */
    private fun resolveSayimColumns(headerRow: org.apache.poi.ss.usermodel.Row?): Map<String, Int> {
        val defaults = mapOf(
            "barkod" to 0, "kategori" to 1, "urunAdi" to 2, "marka" to 3,
            "model" to 4, "seriNo" to 5, "lokasyonBarkodu" to 6, "zimmet" to 7, "sayimNotu" to 8
        )
        if (headerRow == null) return defaults

        val map = mutableMapOf<String, Int>()
        for (c in 0 until headerRow.lastCellNum) {
            val raw = headerRow.getCell(c)?.toString()?.trim()?.lowercase(java.util.Locale.forLanguageTag("tr")) ?: continue
            val norm = raw.replace("ı", "i").replace("ü", "u").replace("ö", "o")
                .replace("ş", "s").replace("ç", "c").replace("ğ", "g")
            when {
                norm.contains("lokasyon") -> map["lokasyonBarkodu"] = c
                norm.contains("barkod") || norm.contains("plaka") -> map["barkod"] = c
                norm.contains("kategori") -> map["kategori"] = c
                norm.contains("urun") -> map["urunAdi"] = c
                norm.contains("marka") -> map["marka"] = c
                norm.contains("model") -> map["model"] = c
                norm.contains("seri") -> map["seriNo"] = c
                norm.contains("zimmet") -> map["zimmet"] = c
                norm.contains("not") -> map["sayimNotu"] = c
            }
        }
        return if (map.isEmpty()) defaults else map
    }

    data class SayimImportResult(
        val items: List<SayimKayitEntity>,
        val errors: List<String>
    )
}
