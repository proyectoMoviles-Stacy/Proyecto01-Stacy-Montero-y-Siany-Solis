package com.gastroloop.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gastroloop.app.RepositoryProvider
import com.gastroloop.app.data.local.entities.FoodOfferEntity
import androidx.room.migration.Migration
@Database(
    entities = [FoodOfferEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun foodOfferDao(): FoodOfferDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gastroloop_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(
                        DatabaseCallback(context.applicationContext)
                    )
                    .build()

                INSTANCE = instance

                instance
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
            CREATE TABLE food_offers_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                restaurantId INTEGER NOT NULL,
                categoryId INTEGER NOT NULL,
                name TEXT NOT NULL,
                description TEXT NOT NULL,
                originalPrice REAL NOT NULL,
                discountedPrice REAL NOT NULL,
                quantityAvailable INTEGER NOT NULL,
                imageUrl TEXT NOT NULL,
                pickupStartTime TEXT NOT NULL,
                pickupEndTime TEXT NOT NULL,
                isAvailable INTEGER NOT NULL
            )
            """.trimIndent()
                )

                db.execSQL(
                    "INSERT INTO food_offers_new SELECT * FROM food_offers"
                )

                db.execSQL("DROP TABLE food_offers")

                db.execSQL(
                    "ALTER TABLE food_offers_new RENAME TO food_offers"
                )
            }
        }
    }

    private class DatabaseCallback(
        private val context: Context
    ) : RoomDatabase.Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {

            super.onCreate(db)

            // Insert the original offers only once
            val offers = RepositoryProvider.getInitialOffers(context)

            for (offer in offers) {

                val values = ContentValues()

                values.put("id", offer.id)
                values.put("restaurantId", offer.restaurantId)
                values.put("categoryId", offer.categoryId)
                values.put("name", offer.name)
                values.put("description", offer.description)
                values.put("originalPrice", offer.originalPrice)
                values.put("discountedPrice", offer.discountedPrice)
                values.put("quantityAvailable", offer.quantityAvailable)
                values.put("imageUrl", offer.imageUrl)
                values.put("pickupStartTime", offer.pickupStartTime)
                values.put("pickupEndTime", offer.pickupEndTime)
                values.put("isAvailable", if (offer.isAvailable) 1 else 0)

                db.insert(
                    "food_offers",
                    SQLiteDatabase.CONFLICT_ABORT,
                    values
                )
            }
        }
    }
}