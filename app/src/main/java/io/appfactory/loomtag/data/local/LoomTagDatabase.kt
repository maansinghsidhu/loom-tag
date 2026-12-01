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

        @Volatile
        private var instanceAppContext: Context? = null

        fun getInstance(context: Context): LoomTagDatabase {
            val appContext = context.applicationContext ?: context
            val existing = instance
            return if (existing != null && instanceAppContext === appContext) {
                existing
            } else {
                synchronized(this) {
                    val current = instance
                    if (current != null && instanceAppContext === appContext) {
                        current
                    } else {
                        Room.databaseBuilder(
                            appContext,
                            LoomTagDatabase::class.java,
                            "loom_tag.db",
                        ).build().also {
                            instance = it
                            instanceAppContext = appContext
                        }
                    }
                }
            }
        }
    }
}
