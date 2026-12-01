package io.appfactory.loomtag.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [GarmentEntity::class], version = 1, exportSchema = true)
abstract class LoomTagDatabase : RoomDatabase() {
    abstract fun garmentDao(): GarmentDao

    companion object {
        @Volatile
        private var instance: LoomTagDatabase? = null

        fun getInstance(context: Context): LoomTagDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                LoomTagDatabase::class.java,
                "loom_tag.db",
            ).build().also { instance = it }
        }
    }
}
