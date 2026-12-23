package com.dosayim.app

import com.dosayim.app.data.entity.*
import com.dosayim.app.ui.viewmodel.ItemFormState
import com.dosayim.app.utils.CustomerWorkbook
import com.dosayim.app.utils.customerCsv
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream

class RecordsTest {
    private val item = ItemEntity(7, "taşıt", "araç", "ACME", "a2", "34 ab-123", 567, 1, "depo",
        "görüldü", "acme", "ışık", "/docs/a.jpg")
    private val customer = CustomerDataEntity(11, urunAdi = "araç", barkod = "34 AB 123", cariKod = "001200")
    private val draft = ItemFormState(seriNo = "34ab123", barkod = 321, urunAdi = "TEST", lokasyonNo = "A", isDirty = true)

    @Test fun turkishTextAndPath() {
        assertEquals("İZMİR IŞIK", "izmir ışık".caps())
        assertEquals("/docs/a.jpg", item.capitalized().resimDosyaYolu)
        assertTrue(customer.matches("0012"))
    }

    @Test fun allMatchingColumns() {
        assertEquals(listOf("PLAKA"), item.matchingFields("34AB123"))
        assertEquals(listOf("MARKA", "AÇIKLAMA"), item.matchingFields("acme"))
        assertEquals(listOf("ZİMMET"), item.matchingFields("IŞIK"))
        assertEquals(listOf("BARKOD"), item.matchingFields("567"))
        assertTrue(item.matchingFields("  ").isEmpty())
    }

    @Test fun customerCardCreatesUnsavedDraftAndChecksInventory() {
        val row = customer.copy(lokasyonNo = "izmir", marka = "a", adet = 2, seriNo = "VIN")
        val form = ItemFormState.fromCustomer(row)
        val index = PlateIndex(emptyList(), listOf(row))
        assertEquals(0, form.id)
        assertFalse(form.isSaved)
        assertEquals("34 AB 123", form.seriNo)
        assertEquals("İZMİR", form.lokasyonNo)
        assertEquals("A", form.marka)
        assertEquals(2, form.adet)
        assertEquals("001200", form.sourceCustomer?.cariKod)
        assertEquals(0L, form.barkod)
        assertFalse(form.checked(index).decisionRequired)
        assertFalse(form.checked(index).canSave)
        assertTrue(form.copy(barkod = 123).checked(index).canSave)
        val duplicate = form.copy(barkod = 123).checked(PlateIndex(listOf(item), listOf(row)))
        assertEquals(item.id, duplicate.existingItem?.id)
        assertFalse(duplicate.canSave)
        assertEquals("VIN", ItemFormState.fromCustomer(row.copy(barkod = "")).seriNo)
    }

    @Test fun pendingLookupCannotSave() {
        assertFalse(draft.checked(null).canSave)
        assertFalse(draft.checked(PlateIndex(listOf(item), listOf(customer))).canSave)
        assertFalse(draft.copy(seriNo = "", barkod = 567).checked(PlateIndex(listOf(item), emptyList())).canSave)
    }

    @Test fun matchKeepsDraftUntilExplicitChoice() {
        val index = PlateIndex(emptyList(), listOf(customer))
        val found = draft.checked(index)
        assertFalse(found.canSave)
        assertEquals("TEST", found.urunAdi)
        val filled = found.fillFrom(found.customerMatches.single()).checked(index)
        assertTrue(filled.canSave)
        assertFalse(filled.isSaved)
        assertEquals(0, filled.id)
        assertEquals("ARAÇ", filled.urunAdi)
        assertEquals(321L, filled.barkod)
        assertFalse(filled.copy(isLoading = true).canSave)
        assertFalse(ItemFormState().checked(index).decisionRequired)
    }

    @Test fun existingItemWinsAndEditingSelfIsAllowed() {
        val index = PlateIndex(listOf(item), listOf(customer))
        val found = draft.checked(index)
        assertEquals(7, found.existingItem?.id)
        assertTrue(draft.copy(id = 7, acceptedKey = "34AB123", barkod = 567).checked(index).canSave)
        assertTrue(draft.copy(seriNo = "34AB124").checked(index).canSave)
    }

    @Test fun ambiguousCustomerMatchStaysBlocked() {
        val index = PlateIndex(emptyList(), listOf(customer, customer.copy(id = 12)))
        assertEquals(2, draft.checked(index).customerMatches.size)
        assertFalse(draft.checked(index).canSave)
        assertEquals(1, draft.checked(PlateIndex(emptyList(), listOf(customer.copy(barkod = "", seriNo = "34ab123")))).customerMatches.size)
    }

    @Test fun excelFromPoiWithReorderedColumnsAndRealNumberFormats() {
        val bytes = ByteArrayOutputStream()
        XSSFWorkbook().use { book ->
            val sheet = book.createSheet()
            val h = sheet.createRow(0)
            h.createCell(0).setCellValue("Cari Kod")
            h.createCell(1).setCellValue("Ürün Adı")
            h.createCell(3).setCellValue("Plaka")
            val row = sheet.createRow(1)
            row.createCell(0).setCellValue(1234567890123.0)
            row.createCell(1).setCellValue("Ä & İ")
            row.createCell(3).setCellValue("34 AB 123")
            sheet.createRow(2).createCell(0).apply {
                setCellValue(123.0)
                cellStyle = book.createCellStyle().apply { dataFormat = book.createDataFormat().getFormat("000000") }
            }
            sheet.createRow(3).createCell(0).setCellValue("00123456789012345678")
            sheet.createRow(4).createCell(0).setCellValue("1.23456789E+12")
            book.write(bytes)
        }
        val rows = CustomerWorkbook.read(bytes.toByteArray().inputStream()).items
        assertEquals(listOf("1234567890123", "000123", "00123456789012345678", "1234567890000"), rows.map { it.cariKod })
        assertEquals("Ä & İ", rows.first().urunAdi)
        assertEquals("34 AB 123", rows.first().barkod)
    }

    @Test fun exportedExcelIsTextAndReadableInPoi() {
        val bytes = ByteArrayOutputStream()
        val c = customer.copy(id = 0, urunAdi = "A&B <1>", cariKod = "0000123456789012345")
        CustomerWorkbook.write(bytes, listOf(c))
        val data = bytes.toByteArray()
        XSSFWorkbook(data.inputStream()).use { book ->
            assertEquals(c.cariKod, book.getSheetAt(0).getRow(1).getCell(9).stringCellValue)
        }
        assertEquals(c, CustomerWorkbook.read(data.inputStream()).items.single())
    }

    @Test fun reimportFillsMissingCodeWithoutChangingOtherAccounts() {
        val previous = customer.copy(cariKod = "")
        val incoming = customer.copy(id = 0)
        val changes = customerChanges(listOf(previous), listOf(incoming, incoming))
        assertEquals(listOf(customer.capitalized()), changes)
        assertTrue(customerChanges(changes, listOf(incoming)).isEmpty())
        val second = customerChanges(changes, listOf(incoming.copy(cariKod = "001201")))
        assertEquals(0, second.single().id)
    }

    @Test fun originalCustomerCsv() {
        val csv = "kategori,urunAdi,marka,model,seriNo,barkod,adet,lokasyonNo,zimmet\n" +
            "ARAÇ,\"A,B\",,,,34 AB 123,1,A,\nBAD"
        val result = customerCsv(csv.reader().buffered())
        assertEquals("A,B", result.items.single().urunAdi)
        assertEquals("34 AB 123", result.items.single().barkod)
        assertEquals(1, result.errors.size)
    }
}
