package com.dosayim.app

import com.dosayim.app.data.entity.*
import com.dosayim.app.ui.viewmodel.*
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

    @Test fun countRequiresAnExactNonEmptyPlateAndIgnoresLocation() {
        val customers = listOf(
            customer.copy(lokasyonNo = "FARKLI"),
            customer.copy(id = 12, barkod = "34 AB 12"),
            customer.copy(id = 13, barkod = "", seriNo = ""),
            customer.copy(id = 14, barkod = " -- "),
            customer.copy(id = 15, barkod = "06 BB 777", seriNo = "34 AB 123"),
            customer.copy(id = 16, barkod = "34ab123")
        )
        val rows = customerCountRows(customers, listOf("", "-", item.seriNo, "34 AB 123"))
        assertEquals(listOf(11, 16), rows.filter { it.counted }.map { it.customer.id })
        assertEquals(listOf(12, 13, 14, 15), rows.filterNot { it.counted }.map { it.customer.id })
    }

    @Test fun countTracksSavedPlatesIncludingLegacySerialOnlyRows() {
        val row = customer.copy(barkod = "  ", seriNo = "34 AB 123")
        val plate = ItemFormState.fromCustomer(row).seriNo
        assertEquals(row.plate, plate)
        fun counted(vararg plates: String) = customerCountRows(listOf(row), plates.toList()).single().counted
        assertFalse(counted())
        assertTrue(counted(plate))
        assertTrue(counted("34 ab-123"))
        assertFalse(counted("34 AB 124"))
        assertFalse(counted())
    }

    @Test fun countFiltersAndCountersRespectCustomerSearch() {
        val rows = customerCountRows(listOf(
            customer, customer.copy(id = 12, barkod = "06 BB 777"),
            customer.copy(id = 13, barkod = "07 CC 888", cariKod = "9988")
        ), listOf("34 AB 123", "07 CC 888"))
        val results = CustomerResults(rows, "0012")
        assertEquals(2, results[CountFilter.ALL].size)
        assertEquals(11, results[CountFilter.COUNTED].single().customer.id)
        assertEquals(12, results[CountFilter.PENDING].single().customer.id)
        assertEquals(2, CustomerResults(rows, "")[CountFilter.COUNTED].size)
        assertTrue(CustomerResults(rows, "no match")[CountFilter.ALL].isEmpty())
    }

    @Test fun locationCodeIsExactAndCombinesWithSearchAndBarcodeRange() {
        val a = item.copy(lokasyonNo = "A-1")
        val b = item.copy(id = 8, barkod = 568, lokasyonNo = " a-1 ")
        val c = item.copy(id = 9, barkod = 569, lokasyonNo = "A-10")
        val d = item.copy(id = 10, barkod = 570, lokasyonNo = "A-1", marka = "OTHER")
        val rows = listOf(a, b, c, d, item.copy(id = 11, lokasyonNo = " "))
        val state = BulkManagementState(isFiltered = true, searchCriteria = SearchCriteria(lokasyonNo = " a-1 "))
        assertEquals(listOf(a, b, d), state.resultsFor(rows))
        assertEquals(mapOf("A-1" to 3, "A-10" to 1), locationCounts(rows))
        val combined = state.copy(searchCriteria = SearchCriteria(
            lokasyonNo = "A-1", genelArama = "ACME", ilkBarkod = 568, sonBarkod = 569))
        assertEquals(listOf(b), combined.resultsFor(rows))
        assertTrue(state.copy(searchCriteria = SearchCriteria(lokasyonNo = "A")).resultsFor(rows).isEmpty())
        assertEquals(rows, BulkManagementState().resultsFor(rows))
    }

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

    @Test fun openExistingRecordUsesItsIdAndAllowsUpdatingIt() {
        val index = PlateIndex(listOf(item), listOf(customer))
        val opened = ItemFormState.fromItem(item).checked(index)
        assertEquals(item.id, opened.id)
        assertEquals(item.resimDosyaYolu, opened.resimDosyaYolu)
        assertFalse(opened.decisionRequired)
        assertFalse(opened.canSave)
        assertTrue(opened.canCopy)
        val edited = opened.copy(isDirty = true, lokasyonNo = "B-02")
        assertTrue(edited.canSave)
        assertFalse(edited.canCopy)
        assertFalse(ItemFormState.fromCustomer(customer).checked(index).canCopy)
    }

    @Test fun copyUsesOpenRecordEvenWithLargerBarcodeInAnotherLocation() {
        val source = item.copy(barkod = 125, lokasyonNo = "A-01", adet = 3)
        val largest = item.copy(id = 33, barkod = 9999, lokasyonNo = "B-02", seriNo = "other")
        val form = ItemFormState.fromItem(source).checked(PlateIndex(listOf(source, largest), emptyList()))
        val copy = form.copies(1).single()
        assertEquals(0, copy.id)
        assertEquals(126L, copy.barkod)
        assertEquals("A-01", copy.lokasyonNo)
        assertEquals(source.model, copy.model)
        assertEquals("", copy.seriNo)
        assertEquals(1, copy.adet)
        assertEquals(listOf(126L, 127L, 128L), form.copies(3).map { it.barkod })
        assertTrue(form.copies(3).all { it.lokasyonNo == "A-01" })
        assertEquals(126L..128L, form.copyRange(3))
    }

    @Test fun copyDetectsConflictInTheSelectedRangeWithoutSkippingNumbers() {
        val index = PlateIndex(listOf(item, item.copy(id = 8, barkod = 569)), emptyList())
        val form = ItemFormState.fromItem(item).checked(index)
        assertNull(index.firstUsedBarcode(form.copyRange(1)!!))
        assertEquals(569L, index.firstUsedBarcode(form.copyRange(3)!!))
        val next = ItemFormState.fromItem(item.copy(barkod = 568)).checked(index)
        assertEquals(569L, index.firstUsedBarcode(next.copyRange(1)!!))
    }

    @Test fun blankInventoryTemplateHasTheCorrectHeadersAndNoExampleData() {
        val output = ByteArrayOutputStream()
        CustomerWorkbook.writeInventory(output, emptyList())
        val rows = CustomerWorkbook.readRows(output.toByteArray().inputStream())
        assertEquals(1, rows.size)
        val data = mapOf(2 to "ARAÇ", 5 to "34 AA 444", 6 to "125", 8 to "A-01")
        val imported = com.dosayim.app.utils.ExcelImporter.parseInventory(rows + listOf(data))
        assertEquals("34 AA 444", imported.items.single().seriNo)
        assertEquals(125L, imported.items.single().barkod)
        assertEquals("A-01", imported.items.single().lokasyonNo)
    }

    @Test fun invalidCopyRangesCannotWrapOrUseDrafts() {
        val form = ItemFormState.fromItem(item).checked(PlateIndex(listOf(item), emptyList()))
        assertNull(form.copyRange(0))
        assertNull(form.copyRange(1001))
        assertNull(form.copy(barkod = Long.MAX_VALUE).copyRange(1))
        assertNull(form.copy(barkod = Long.MAX_VALUE - 1).copyRange(2))
        assertNull(form.copy(isLoading = true).copyRange(1))
        assertNull(form.copy(id = 0).copyRange(1))
    }

    @Test fun returningFromFormKeepsSearchAndOrder() {
        val state = BulkManagementState(isFiltered = true, searchCriteria = SearchCriteria(genelArama = "depo"),
            sortField = SortField.BARKOD, sortOrder = SortOrder.DESCENDING)
        val newItem = item.copy(id = 8, barkod = 568, seriNo = "")
        val other = item.copy(id = 9, barkod = 999, lokasyonNo = "MERKEZ")
        assertEquals(listOf(newItem, item), state.resultsFor(listOf(item, other, newItem)))
        val duplicates = state.copy(duplicatesOnly = true)
        assertTrue(duplicates.resultsFor(listOf(newItem, item, other)).isEmpty())
        assertEquals(2, duplicates.resultsFor(listOf(item, item.copy(id = 10), other)).size)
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
