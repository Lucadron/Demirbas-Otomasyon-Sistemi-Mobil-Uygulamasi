package com.dosayim.app.data.repository

import com.dosayim.app.data.dao.CustomerDataDao
import com.dosayim.app.data.entity.CustomerDataEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.dosayim.app.data.entity.capitalized

class CustomerDataRepository(private val customerDataDao: CustomerDataDao) {

    val allCustomers: Flow<List<CustomerDataEntity>> = customerDataDao.getAllCustomers().map { rows -> rows.map { it.capitalized() } }

    val customerCount: Flow<Int> = customerDataDao.getCustomerCount()

    suspend fun getCustomerById(id: Int): CustomerDataEntity? {
        return customerDataDao.getCustomerById(id)
    }

    /**
     * Lookup kuralı: Yeni Kayıt.Seri No == Müşteri Verileri.Barkod
     */
    suspend fun findByBarkod(barkod: String): CustomerDataEntity? {
        if (barkod.isBlank()) return null
        return customerDataDao.findByBarkod(barkod)
    }

    suspend fun insertCustomer(item: CustomerDataEntity): Long {
        return customerDataDao.insertCustomer(item.capitalized())
    }

    suspend fun insertCustomers(items: List<CustomerDataEntity>): Int {
        return customerDataDao.importChanges(items)
    }

    suspend fun updateCustomer(item: CustomerDataEntity) {
        customerDataDao.updateCustomer(item.capitalized())
    }

    suspend fun deleteCustomer(item: CustomerDataEntity) {
        customerDataDao.deleteCustomer(item)
    }

    suspend fun deleteAllCustomers() {
        customerDataDao.deleteAllCustomers()
    }
}
