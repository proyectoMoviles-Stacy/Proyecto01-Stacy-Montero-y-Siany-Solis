package com.gastroloop.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gastroloop.app.RepositoryProvider
import com.gastroloop.app.data.local.entities.FoodOfferEntity
import com.gastroloop.app.data.local.entities.UserEntity
import com.gastroloop.app.data.local.entities.FavoriteEntity
import com.gastroloop.app.data.local.entities.AddressEntity
import com.gastroloop.app.data.local.entities.CartItemEntity
import com.gastroloop.app.data.local.entities.ReservationEntity
import com.gastroloop.app.data.local.entities.ReservationItemEntity

@Database(
    entities = [
        FoodOfferEntity::class,
        UserEntity::class,
        FavoriteEntity::class,
        AddressEntity::class,
        CartItemEntity::class,
        ReservationEntity::class,
        ReservationItemEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun foodOfferDao(): FoodOfferDao

    abstract fun userDao(): UserDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun addressDao(): AddressDao

    abstract fun cartDao(): CartDao

    abstract fun reservationDao(): ReservationDao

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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .addCallback(
                        DatabaseCallback(context.applicationContext)
                    )
                    .build()

                INSTANCE = instance

                instance
            }
        }

        // Preserve the original food offer migration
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

        // Add the users table
        private val MIGRATION_2_3 = object : Migration(2, 3) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS users (
                        email TEXT NOT NULL PRIMARY KEY,
                        fullName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        role TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        // Add the favorites table
        private val MIGRATION_3_4 = object : Migration(3, 4) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS favorites (
                        userEmail TEXT NOT NULL,
                        offerId INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        PRIMARY KEY(userEmail, offerId)
                    )
                    """.trimIndent()
                )
            }
        }

        // Add the addresses table
        private val MIGRATION_4_5 = object : Migration(4, 5) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS addresses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        email TEXT NOT NULL,
                        name TEXT NOT NULL,
                        province TEXT NOT NULL,
                        canton TEXT NOT NULL,
                        description TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        // Add the cart items table
        private val MIGRATION_5_6 = object : Migration(5, 6) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cart_items (
                        userEmail TEXT NOT NULL,
                        offerId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        restaurant TEXT NOT NULL,
                        price INTEGER NOT NULL,
                        quantity INTEGER NOT NULL,
                        PRIMARY KEY(userEmail, offerId)
                    )
                    """.trimIndent()
                )
            }
        }

        // Add reservations and reservation items
        private val MIGRATION_6_7 = object : Migration(6, 7) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reservations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        customerEmail TEXT NOT NULL,
                        customerName TEXT NOT NULL,
                        total INTEGER NOT NULL,
                        paymentMethod TEXT NOT NULL,
                        date TEXT NOT NULL,
                        status TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reservation_items (
                        reservationId INTEGER NOT NULL,
                        offerId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        restaurant TEXT NOT NULL,
                        price INTEGER NOT NULL,
                        quantity INTEGER NOT NULL,
                        PRIMARY KEY(reservationId, offerId),
                        FOREIGN KEY(reservationId)
                            REFERENCES reservations(id)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE
                    )
                    """.trimIndent()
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

                values.put(
                    "isAvailable",
                    if (offer.isAvailable) 1 else 0
                )

                db.insert(
                    "food_offers",
                    SQLiteDatabase.CONFLICT_ABORT,
                    values
                )
            }
        }
    }
}