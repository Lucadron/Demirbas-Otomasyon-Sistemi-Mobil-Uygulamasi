package com.dosayim.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import com.dosayim.app.data.dao.AutocompleteUsageDao
import com.dosayim.app.data.dao.CatalogDao
import com.dosayim.app.data.dao.CustomerDataDao
import com.dosayim.app.data.dao.ItemDao
import com.dosayim.app.data.dao.KategoriDao
import com.dosayim.app.data.dao.LokasyonDao
import com.dosayim.app.data.dao.ProductDao
import com.dosayim.app.data.dao.SayimKayitDao
import com.dosayim.app.data.entity.AutocompleteUsageEntity
import com.dosayim.app.data.entity.CatalogItemEntity
import com.dosayim.app.data.entity.CustomerDataEntity
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.entity.KategoriEntity
import com.dosayim.app.data.entity.LokasyonEntity
import com.dosayim.app.data.entity.Product
import com.dosayim.app.data.entity.SayimKayitEntity

@Database(
    entities = [ItemEntity::class, Product::class, KategoriEntity::class, LokasyonEntity::class, AutocompleteUsageEntity::class, CatalogItemEntity::class, CustomerDataEntity::class, SayimKayitEntity::class],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun productDao(): ProductDao
    abstract fun kategoriDao(): KategoriDao
    abstract fun lokasyonDao(): LokasyonDao
    abstract fun autocompleteUsageDao(): AutocompleteUsageDao
    abstract fun catalogDao(): CatalogDao
    abstract fun customerDataDao(): CustomerDataDao
    abstract fun sayimKayitDao(): SayimKayitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "dosayim_database"
                )
                    .addMigrations(object : Migration(10, 11) {
                        override fun migrate(db: SupportSQLiteDatabase) {
                            db.execSQL("ALTER TABLE musteri_verileri ADD COLUMN cariKod TEXT NOT NULL DEFAULT ''")
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
