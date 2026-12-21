package com.dosayim.app.utils

import com.dosayim.app.data.entity.CustomerDataEntity
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.entity.caps
import com.dosayim.app.utils.ExcelImporter.CustomerImportResult
import java.io.*
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler

/** Reads the stored XLSX value directly, without rounding identifiers through Double. */
internal object CustomerWorkbook {
    private val headers = listOf("KATEGORİ", "ÜRÜN ADI", "MARKA", "MODEL", "SERİ NO",
        "BARKOD", "ADET", "LOKASYON NO", "ZİMMET", "CARİ KOD")
    private val exponent = Regex("""[0-9]{1,40}([.,][0-9]{1,40})?[eE][+-]?[0-9]{1,2}""")

    internal fun code(raw: String): String {
        val value = raw.trim()
        return if (exponent.matches(value)) BigDecimal(value.replace(',', '.')).stripTrailingZeros().toPlainString()
        else value
    }

    private fun column(value: String): Int {
        val key = value.caps().replace('İ', 'I').replace('Ü', 'U').replace('Ş', 'S')
            .replace('Ö', 'O').replace('Ç', 'C').replace('Ğ', 'G').filter { it.isLetterOrDigit() }
        return when {
            key.startsWith("CARIKOD") -> 9
            "KATEGORI" in key -> 0
            "URUN" in key -> 1
            "MARKA" in key -> 2
            "MODEL" in key -> 3
            "SERI" in key -> 4
            "BARKOD" in key || "PLAKA" in key -> 5
            "ADET" in key -> 6
            "LOKASYON" in key -> 7
            "ZIMMET" in key -> 8
            else -> -1
        }
    }

    fun parse(rows: Sequence<Map<Int, String>>): CustomerImportResult {
        val iterator = rows.filter { row -> row.values.any { it.isNotBlank() } }.iterator()
        require(iterator.hasNext()) { "Çalışma sayfası boş." }
        val mapping = iterator.next().entries.associate { column(it.value) to it.key }
        require(mapping.keys.any { it >= 0 }) { "Müşteri sütunları bulunamadı." }
        val items = mutableListOf<CustomerDataEntity>()
        val errors = mutableListOf<String>()
        var n = 1
        iterator.forEach { row ->
            n++
            fun cell(i: Int) = mapping[i]?.let { row[it] }?.trim().orEmpty()
            if (listOf(1, 4, 5, 9).all { cell(it).isBlank() }) {
                errors.add("Satır $n: Ürün, plaka ve cari kod boş.")
            } else {
                items.add(CustomerDataEntity(
                    kategori = cell(0), urunAdi = cell(1), marka = cell(2), model = cell(3),
                    seriNo = cell(4), barkod = cell(5), adet = cell(6).toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    lokasyonNo = cell(7), zimmet = cell(8), cariKod = code(cell(9))
                ))
            }
        }
        return CustomerImportResult(items, errors)
    }

    private fun xml(data: ByteArray, handler: DefaultHandler) {
        val content = data.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        require("<!DOCTYPE" !in content && "<!ENTITY" !in content) { "Geçersiz Excel XML." }
        SAXParserFactory.newInstance().apply { isNamespaceAware = true }.newSAXParser()
            .parse(InputSource(StringReader(content)), handler)
    }

    fun read(input: InputStream): CustomerImportResult = parse(readRows(input).asSequence())

    fun readRows(input: InputStream): List<Map<Int, String>> {
        val files = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            val buf = ByteArray(8192)
            var budget = 32 * 1024 * 1024
            var count = 0
            while (true) {
                val name = zip.nextEntry?.name ?: break
                require(++count < 2000) { "Çok fazla Excel bileşeni." }
                val keep = name in listOf("xl/sharedStrings.xml", "xl/styles.xml", "xl/workbook.xml",
                    "xl/_rels/workbook.xml.rels") || name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")
                val out = if (keep) ByteArrayOutputStream() else null
                while (true) {
                    val n = zip.read(buf)
                    if (n < 0) break
                    budget -= n
                    require(budget >= 0) { "Excel çok büyük. Dosyayı küçük parçalara ayırın." }
                    out?.write(buf, 0, n)
                }
                if (out != null) files[name] = out.toByteArray()
            }
        }
        var firstSheet: String? = null
        files["xl/workbook.xml"]?.let { data ->
            xml(data, object : DefaultHandler() {
                override fun startElement(uri: String, tag: String, q: String, a: Attributes) {
                    if (tag == "sheet" && firstSheet == null) firstSheet = a.getValue("r:id")
                }
            })
        }
        var target = "xl/worksheets/sheet1.xml"
        files["xl/_rels/workbook.xml.rels"]?.let { data ->
            xml(data, object : DefaultHandler() {
                override fun startElement(uri: String, tag: String, q: String, a: Attributes) {
                    if (tag == "Relationship" && a.getValue("Id") == firstSheet) {
                        val path = a.getValue("Target")
                        target = if (path.startsWith("/")) path.drop(1) else "xl/$path"
                    }
                }
            })
        }
        val strings = mutableListOf<String>()
        files["xl/sharedStrings.xml"]?.let { data ->
            xml(data, object : DefaultHandler() {
                val value = StringBuilder()
                var capture = false
                override fun startElement(uri: String, tag: String, q: String, a: Attributes) {
                    if (tag == "si") value.clear()
                    capture = tag == "t"
                }
                override fun characters(c: CharArray, s: Int, n: Int) { if (capture) value.append(c, s, n) }
                override fun endElement(uri: String, tag: String, q: String) {
                    capture = false
                    if (tag == "si") strings.add(value.toString())
                }
            })
        }
        val widths = mutableListOf<Int>()
        files["xl/styles.xml"]?.let { data ->
            xml(data, object : DefaultHandler() {
                val formats = mutableMapOf<String, Int>()
                var cellFormats = false
                override fun startElement(uri: String, tag: String, q: String, a: Attributes) {
                    if (tag == "cellXfs") cellFormats = true
                    if (tag == "numFmt") {
                        val fmt = a.getValue("formatCode").orEmpty()
                        if (fmt.matches(Regex("0{2,64}"))) formats[a.getValue("numFmtId")] = fmt.length
                    }
                    if (cellFormats && tag == "xf") widths.add(formats[a.getValue("numFmtId")] ?: 0)
                }
                override fun endElement(uri: String, tag: String, q: String) {
                    if (tag == "cellXfs") cellFormats = false
                }
            })
        }
        val rows = mutableListOf<Map<Int, String>>()
        xml(requireNotNull(files[target]) { "Çalışma sayfası bulunamadı." }, object : DefaultHandler() {
            var row = mutableMapOf<Int, String>()
            var col = -1
            var type = ""
            var width = 0
            var capture = false
            val value = StringBuilder()
            override fun startElement(uri: String, tag: String, q: String, a: Attributes) {
                when (tag) {
                    "row" -> { row = mutableMapOf(); col = -1 }
                    "c" -> {
                        val ref = a.getValue("r").orEmpty().takeWhile { it in 'A'..'Z' }
                        col = if (ref.isEmpty()) col + 1 else ref.fold(0) { x, c -> x * 26 + (c - 'A') + 1 } - 1
                        type = a.getValue("t").orEmpty()
                        width = widths.getOrNull(a.getValue("s")?.toIntOrNull() ?: 0) ?: 0
                        value.clear()
                    }
                    "v", "t" -> capture = true
                }
            }
            override fun characters(c: CharArray, s: Int, n: Int) { if (capture) value.append(c, s, n) }
            override fun endElement(uri: String, tag: String, q: String) {
                capture = false
                when (tag) {
                    "c" -> {
                        val raw = value.toString()
                        row[col] = when (type) {
                            "s" -> strings[raw.toInt()]
                            "", "n" -> {
                                val number = raw.toBigDecimalOrNull()
                                require(number == null || number.scale() in -100..100) { "Geçersiz sayı." }
                                val plain = number?.stripTrailingZeros()?.toPlainString().orEmpty()
                                if (plain.isNotEmpty() && plain.all { it.isDigit() }) plain.padStart(width, '0') else plain
                            }
                            "e" -> ""
                            else -> raw
                        }
                    }
                    "row" -> rows.add(row)
                }
            }
        })
        return rows
    }

    fun write(output: OutputStream, customers: List<CustomerDataEntity>) {
        writeRows(output, "MÜŞTERİ KAYITLARI", headers, customers.asSequence().map { c ->
            listOf(c.kategori, c.urunAdi, c.marka, c.model, c.seriNo, c.barkod,
                c.adet.toString(), c.lokasyonNo, c.zimmet, c.cariKod)
        })
    }

    fun writeInventory(output: OutputStream, items: List<ItemEntity>) {
        val labels = listOf("ID", "KATEGORİ", "ÜRÜN ADI", "MARKA", "MODEL", "SERİ NO", "BARKOD",
            "ADET", "LOKASYON NO", "SAYIM NOTU", "AÇIKLAMA", "RESİM YOLU", "KAYIT TARİHİ", "ZİMMET")
        writeRows(output, "SAYIM VERİLERİ", labels, items.asSequence().map { i ->
            listOf(i.id.toString(), i.kategori, i.urunAdi, i.marka, i.model, i.seriNo, i.barkod.toString(),
                i.adet.toString(), i.lokasyonNo, i.sayimNotu.orEmpty(), i.aciklama.orEmpty(),
                i.resimDosyaYolu, java.time.Instant.ofEpochMilli(i.kayitTarihi).toString(), i.zimmet.orEmpty())
        })
    }

    private fun writeRows(output: OutputStream, title: String, labels: List<String>, rows: Sequence<List<String>>) {
        val ns = "http://schemas.openxmlformats.org"
        val main = "$ns/spreadsheetml/2006/main"
        val rel = "$ns/officeDocument/2006/relationships"
        ZipOutputStream(output).use { zip ->
            val writer = zip.bufferedWriter()
            fun part(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                writer.write(xml)
                writer.flush()
            }
            part("[Content_Types].xml", """<Types xmlns="$ns/package/2006/content-types">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Default Extension="xml" ContentType="application/xml"/>
                <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
            fun relation(type: String, path: String) =
                """<Relationships xmlns="$ns/package/2006/relationships"><Relationship Id="rId1" Type="$rel/$type" Target="$path"/></Relationships>"""
            part("_rels/.rels", relation("officeDocument", "xl/workbook.xml"))
            part("xl/workbook.xml", """<workbook xmlns="$main" xmlns:r="$rel"><sheets><sheet name="$title" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            part("xl/_rels/workbook.xml.rels", relation("worksheet", "worksheets/sheet1.xml"))
            part("xl/worksheets/sheet1.xml", """<worksheet xmlns="$main"><cols><col min="1" max="${labels.size}" width="22" customWidth="1"/></cols><sheetData>""")
            fun row(n: Int, fields: List<String>) {
                writer.write("""<row r="$n">""")
                fields.forEachIndexed { i, field ->
                    val text = field.filter { it >= ' ' || it in "\n\t\r" }.replace("&", "&amp;")
                        .replace("<", "&lt;").replace(">", "&gt;")
                    val ref = ('A' + i).toString() + n
                    writer.write("""<c r="$ref" t="inlineStr"><is><t xml:space="preserve">$text</t></is></c>""")
                }
                writer.write("</row>")
            }
            row(1, labels)
            rows.forEachIndexed { i, values -> row(i + 2, values) }
            writer.write("</sheetData></worksheet>")
            writer.flush()
        }
    }
}
