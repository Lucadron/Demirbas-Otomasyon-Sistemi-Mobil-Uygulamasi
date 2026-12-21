package com.dosayim.app.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.entity.CustomerDataEntity
import com.dosayim.app.data.entity.KategoriEntity
import com.dosayim.app.data.entity.LokasyonEntity
import com.dosayim.app.data.entity.SayimKayitEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFCellStyle
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object ExcelExporter {

    /**
     * ItemEntity listesini Excel dosyasına dönüştürür ve paylaşım Intent'i döndürür
     */
    suspend fun exportToExcelAndGetIntent(
        context: Context,
        items: List<ItemEntity>
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val excelFile = createExcelFile(context, items)
            createShareIntent(context, excelFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Excel dosyası oluşturur
     */
    private fun createExcelFile(context: Context, items: List<ItemEntity>): File {
        val dir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val file = File(dir, "DOSayim_Export_${System.currentTimeMillis()}.xlsx")
        file.outputStream().buffered().use { CustomerWorkbook.writeInventory(it, items) }
        return file
    }

    /**
     * Başlık stili oluşturur
     */
    private fun createHeaderStyle(workbook: XSSFWorkbook): XSSFCellStyle {
        val style = workbook.createCellStyle()
        val font = workbook.createFont()
        font.bold = true
        font.color = IndexedColors.WHITE.index
        style.setFont(font)
        style.fillForegroundColor = IndexedColors.DARK_BLUE.index
        style.fillPattern = FillPatternType.SOLID_FOREGROUND
        style.alignment = HorizontalAlignment.CENTER
        style.verticalAlignment = VerticalAlignment.CENTER
        return style
    }

    /**
     * Tarih stili oluşturur
     */
    private fun createDateStyle(workbook: XSSFWorkbook): XSSFCellStyle {
        val style = workbook.createCellStyle()
        val format = workbook.createDataFormat()
        style.dataFormat = format.getFormat("dd/mm/yyyy hh:mm:ss")
        return style
    }

    /**
     * Kategori listesini Excel'e aktarır ve paylaşım Intent'i döndürür.
     */
    suspend fun exportKategorilerAndGetIntent(
        context: Context,
        kategoriler: List<KategoriEntity>
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val file = createKategoriExcelFile(context, kategoriler)
            createShareIntent(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Lokasyon listesini Excel'e aktarır ve paylaşım Intent'i döndürür.
     */
    suspend fun exportLokasyonlarAndGetIntent(
        context: Context,
        lokasyonlar: List<LokasyonEntity>
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val file = createLokasyonExcelFile(context, lokasyonlar)
            createShareIntent(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun createKategoriExcelFile(context: Context, kategoriler: List<KategoriEntity>): File {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("Kategoriler")
        val headerStyle = createHeaderStyle(workbook)

        val headers = listOf("Kategori No", "Kategori Adı")
        val headerRow = sheet.createRow(0)
        headers.forEachIndexed { index, header ->
            val cell = headerRow.createCell(index)
            cell.setCellValue(header)
            cell.cellStyle = headerStyle
        }

        kategoriler.forEachIndexed { rowIndex, kategori ->
            val row = sheet.createRow(rowIndex + 1)
            row.createCell(0).setCellValue(kategori.kategoriNo.toDouble())
            row.createCell(1).setCellValue(kategori.kategoriAdi)
        }

        for (i in headers.indices) {
            sheet.setColumnWidth(i, 5400)
        }

        return writeToExportFile(context, workbook, "DOSayim_Kategoriler")
    }

    private fun createLokasyonExcelFile(context: Context, lokasyonlar: List<LokasyonEntity>): File {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("Lokasyonlar")
        val headerStyle = createHeaderStyle(workbook)

        val headers = listOf("Lokasyon No", "Organizasyon", "Firma", "Kat", "Lokasyon Adı")
        val headerRow = sheet.createRow(0)
        headers.forEachIndexed { index, header ->
            val cell = headerRow.createCell(index)
            cell.setCellValue(header)
            cell.cellStyle = headerStyle
        }

        lokasyonlar.forEachIndexed { rowIndex, lokasyon ->
            val row = sheet.createRow(rowIndex + 1)
            row.createCell(0).setCellValue(lokasyon.lokasyonNo)
            row.createCell(1).setCellValue(lokasyon.organizasyon)
            row.createCell(2).setCellValue(lokasyon.firma)
            row.createCell(3).setCellValue(lokasyon.kat)
            row.createCell(4).setCellValue(lokasyon.lokasyonAdi)
        }

        for (i in headers.indices) {
            sheet.setColumnWidth(i, 5400)
        }

        return writeToExportFile(context, workbook, "DOSayim_Lokasyonlar")
    }

    /**
     * "Müşteri Verileri" kayıtlarını Excel'e aktarır ve paylaşım Intent'i döndürür.
     */
    suspend fun exportCustomerDataAndGetIntent(
        context: Context,
        customers: List<CustomerDataEntity>
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val file = createCustomerDataExcelFile(context, customers)
            createShareIntent(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * "Müşteri Verileri" için boş Excel şablonu oluşturur ve paylaşım Intent'i döndürür.
     */
    suspend fun exportCustomerDataTemplateAndGetIntent(
        context: Context
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val file = createCustomerDataExcelFile(context, emptyList())
            createShareIntent(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * "Sayım ve Kontrol" kayıtlarını Excel'e aktarır ve paylaşım Intent'i döndürür.
     */
    suspend fun exportSayimAndGetIntent(
        context: Context,
        kayitlar: List<SayimKayitEntity>
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val file = createSayimExcelFile(context, kayitlar)
            createShareIntent(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun createSayimExcelFile(
        context: Context,
        kayitlar: List<SayimKayitEntity>
    ): File {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("Sayım ve Kontrol")
        val headerStyle = createHeaderStyle(workbook)

        val headers = listOf(
            "Barkod", "Kategori", "Ürün Adı", "Marka", "Model",
            "Seri No", "Lokasyon Barkodu", "Zimmet", "Sayım Notu"
        )
        val headerRow = sheet.createRow(0)
        headers.forEachIndexed { index, header ->
            val cell = headerRow.createCell(index)
            cell.setCellValue(header)
            cell.cellStyle = headerStyle
        }

        if (kayitlar.isEmpty()) {
            val example = sheet.createRow(1)
            val exampleData = listOf(
                "35 00 16 0917", "İş Makineleri", "DOZER", "KOMATSU", "D85EX-15",
                "", "LOK-A-101", "", "Var"
            )
            exampleData.forEachIndexed { index, data ->
                example.createCell(index).setCellValue(data)
            }
        } else {
            kayitlar.forEachIndexed { rowIndex, k ->
                val row = sheet.createRow(rowIndex + 1)
                row.createCell(0).setCellValue(k.barkod)
                row.createCell(1).setCellValue(k.kategori)
                row.createCell(2).setCellValue(k.urunAdi)
                row.createCell(3).setCellValue(k.marka)
                row.createCell(4).setCellValue(k.model)
                row.createCell(5).setCellValue(k.seriNo)
                row.createCell(6).setCellValue(k.lokasyonBarkodu)
                row.createCell(7).setCellValue(k.zimmet)
                row.createCell(8).setCellValue(k.sayimNotu)
            }
        }

        for (i in headers.indices) {
            sheet.setColumnWidth(i, 5400)
            val currentWidth = sheet.getColumnWidth(i)
            if (currentWidth > 15000) {
                sheet.setColumnWidth(i, 15000)
            }
        }

        return writeToExportFile(context, workbook, "DOSayim_SayimKontrol")
    }

    private fun createCustomerDataExcelFile(
        context: Context,
        customers: List<CustomerDataEntity>
    ): File {
        val dir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val file = File(dir, "DOSayim_MusteriVerileri_${System.currentTimeMillis()}.xlsx")
        file.outputStream().buffered().use { CustomerWorkbook.write(it, customers) }
        return file
    }

    /**
     * Workbook'u exports klasörüne zaman damgalı bir dosya olarak yazar.
     */
    private fun writeToExportFile(context: Context, workbook: XSSFWorkbook, baseName: String): File {
        val exportDir = File(context.getExternalFilesDir(null), "exports")
        if (!exportDir.exists()) {
            exportDir.mkdirs()
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(exportDir, "${baseName}_$timestamp.xlsx")

        FileOutputStream(file).use { outputStream ->
            workbook.write(outputStream)
        }
        workbook.close()

        return file
    }

    /**
     * Paylaşım Intent'i oluşturur (public)
     */
    fun createShareIntent(context: Context, file: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        // Dosya tipini belirle
        val mimeType = when {
            file.extension == "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            file.extension == "zip" -> "application/zip"
            else -> "*/*"
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "DOSayim - ${file.nameWithoutExtension}")
            putExtra(Intent.EXTRA_TEXT, "DOSayim uygulamasından dışa aktarıldı")

            // URI erişim izni ver - ZORUNLU!
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        // WhatsApp'a özel olarak paylaş (varsa)
        return Intent.createChooser(intent, "Verileri Paylaş").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * WhatsApp'a direkt paylaşım Intent'i
     */
    fun createWhatsAppIntent(context: Context, file: File): Intent? {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "DOSayim - Sayım Verileri")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        return if (intent.resolveActivity(context.packageManager) != null) {
            intent
        } else {
            null // WhatsApp yüklü değil
        }
    }

    /**
     * CSV formatında export (alternatif)
     */
    suspend fun exportToCsv(context: Context, items: List<ItemEntity>): File? =
        withContext(Dispatchers.IO) {
            try {
                val exportDir = File(context.getExternalFilesDir(null), "exports")
                if (!exportDir.exists()) {
                    exportDir.mkdirs()
                }

                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val fileName = "DOSayim_Export_$timestamp.csv"
                val file = File(exportDir, fileName)

                file.bufferedWriter().use { writer ->
                    // Başlık satırı
                    writer.write("ID,Kategori,Ürün Adı,Marka,Model,Seri No,Barkod,Adet,Lokasyon No,Sayım Notu,Açıklama,Resim Yolu,Kayıt Tarihi\n")

                    // Veri satırları
                    items.forEach { item ->
                        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                        val line = listOf(
                            item.id.toString(),
                            escapeCsv(item.kategori),
                            escapeCsv(item.urunAdi),
                            escapeCsv(item.marka),
                            escapeCsv(item.model),
                            escapeCsv(item.seriNo),
                            escapeCsv(item.barkod.toString()),
                            item.adet.toString(),
                            escapeCsv(item.lokasyonNo),
                            escapeCsv(item.sayimNotu ?: ""),
                            escapeCsv(item.aciklama ?: ""),
                            escapeCsv(item.resimDosyaYolu),
                            dateFormat.format(Date(item.kayitTarihi))
                        ).joinToString(",")
                        writer.write("$line\n")
                    }
                }

                file
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

    /**
     * CSV için özel karakterleri kaçış karakteri ile işle
     */
    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    /**
     * Resimleri ZIP dosyasına sıkıştırır
     */
    suspend fun compressImagesToZip(
        context: Context,
        items: List<ItemEntity>
    ): File? = withContext(Dispatchers.IO) {
        try {
            // Resim yolu olan kayıtları filtrele
            val itemsWithImages = items.filter { it.resimDosyaYolu.isNotEmpty() }

            if (itemsWithImages.isEmpty()) {
                return@withContext null
            }

            val exportDir = File(context.getExternalFilesDir(null), "exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val zipFileName = "DOSayim_Images_$timestamp.zip"
            val zipFile = File(exportDir, zipFileName)

            val usedNames = HashSet<String>()
            java.util.zip.ZipOutputStream(java.io.FileOutputStream(zipFile)).use { zipOut ->
                itemsWithImages.forEach { item ->
                    val imageFile = File(item.resimDosyaYolu)

                    if (imageFile.exists()) {
                        // Dosya adı: sadece barkod numarası (örn: 1.jpg, 2.jpg)
                        val baseName = sanitizeFileName(item.barkod.toString())
                        val extension = imageFile.extension
                        var entryName = if (extension.isNotEmpty()) "$baseName.$extension" else baseName

                        // Aynı barkoda sahip birden fazla kayıt olursa çakışmayı önle
                        var counter = 1
                        while (!usedNames.add(entryName)) {
                            entryName = if (extension.isNotEmpty()) {
                                "${baseName}_$counter.$extension"
                            } else {
                                "${baseName}_$counter"
                            }
                            counter++
                        }

                        val entry = java.util.zip.ZipEntry(entryName)
                        zipOut.putNextEntry(entry)

                        imageFile.inputStream().use { input ->
                            input.copyTo(zipOut)
                        }

                        zipOut.closeEntry()
                    }
                }
            }

            zipFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Dosya adı için güvenli karakter setine dönüştürür
     */
    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(50)
    }

    /**
     * Excel ve ZIP'i birlikte paylaşım Intent'i oluşturur
     */
    fun createMultiFileShareIntent(context: Context, excelFile: File, zipFile: File?): Intent {
        val uris = ArrayList<Uri>()

        // Excel dosyası
        uris.add(
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                excelFile
            )
        )

        // ZIP dosyası varsa ekle
        zipFile?.let {
            uris.add(
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    it
                )
            )
        }

        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_SUBJECT, "DOSayim - Sayım Verileri ve Resimler")
            putExtra(
                Intent.EXTRA_TEXT,
                "Sayım verileri (Excel) ve ürün resimleri (ZIP) ekte yer almaktadır."
            )

            // URI erişim izinleri ver - ZORUNLU!
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return Intent.createChooser(intent, "Verileri Paylaş").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
