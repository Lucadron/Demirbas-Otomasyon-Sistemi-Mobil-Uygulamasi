package com.dosayim.app.data.entity

// Use the same plate as the customer-to-inventory form, including legacy serial-only rows.
val CustomerDataEntity.plate: String get() = barkod.ifBlank { seriNo }.trim()

data class CustomerCountRow(val customer: CustomerDataEntity, val counted: Boolean)

fun customerCountRows(
    customers: List<CustomerDataEntity>, recordedPlates: List<String>
): List<CustomerCountRow> {
    val keys = recordedPlates.mapTo(hashSetOf()) { it.codeKey() }
    keys.remove("")
    return customers.map { CustomerCountRow(it, it.plate.codeKey() in keys) }
}

enum class CountFilter(val title: String) {
    ALL("TÜMÜ"), COUNTED("SAYILDI"), PENDING("SAYILMADI")
}

class CustomerResults(rows: List<CustomerCountRow>, query: String) {
    private val matches = if (query.isBlank()) rows else rows.filter { it.customer.matches(query) }
    private val groups = matches.partition { it.counted }

    operator fun get(filter: CountFilter): List<CustomerCountRow> = when (filter) {
        CountFilter.ALL -> matches
        CountFilter.COUNTED -> groups.first
        CountFilter.PENDING -> groups.second
    }
}
