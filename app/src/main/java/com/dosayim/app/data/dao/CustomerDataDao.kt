package com.dosayim.app.data.dao

import androidx.room.Dao
import androidx.room.Transaction
import com.dosayim.app.data.entity.customerChanges
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dosayim.app.data.entity.CustomerDataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDataDao {
    @Query("SELECT * FROM musteri_verileri ORDER BY id ASC")
    fun getAllCustomers(): Flow<List<CustomerDataEntity>>

    @Query("SELECT * FROM musteri_verileri WHERE id = :id")
    suspend fun getCustomerById(id: Int): CustomerDataEntity?

    /**
     * Lookup: "Yeni Kayıt" ekranındaki Seri No değeri ile eşleşen Barkod'a sahip
     * ilk müşteri kaydını döndürür. Karşılaştırma boşluklar kırpılarak yapılır.
     */
    @Query("SELECT * FROM musteri_verileri WHERE TRIM(barkod) = TRIM(:barkod) LIMIT 1")
    suspend fun findByBarkod(barkod: String): CustomerDataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(item: CustomerDataEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(items: List<CustomerDataEntity>)

    @Query("SELECT * FROM musteri_verileri")
    suspend fun snapshot(): List<CustomerDataEntity>

    @Transaction
    suspend fun importChanges(rows: List<CustomerDataEntity>): Int {
        val changes = customerChanges(snapshot(), rows)
        insertCustomers(changes)
        return changes.size
    }

    @Update
    suspend fun updateCustomer(item: CustomerDataEntity)

    @Delete
    suspend fun deleteCustomer(item: CustomerDataEntity)

    @Query("DELETE FROM musteri_verileri")
    suspend fun deleteAllCustomers()

    @Query("SELECT COUNT(*) FROM musteri_verileri")
    fun getCustomerCount(): Flow<Int>
}
