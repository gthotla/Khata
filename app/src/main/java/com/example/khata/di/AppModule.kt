package com.example.khata.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.example.khata.data.DEFAULT_ACCOUNTS
import com.example.khata.data.DEFAULT_CATEGORIES
import com.example.khata.data.KhataDb
import com.example.khata.data.MIGRATION_3_4
import com.example.khata.data.MIGRATION_4_5
import com.example.khata.data.appSettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDb(@ApplicationContext ctx: Context): KhataDb =
        Room.databaseBuilder(ctx, KhataDb::class.java, "khata.db")
            .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideContactDao(db: KhataDb) = db.contacts()

    @Provides
    fun provideEntryDao(db: KhataDb) = db.entries()

    @Provides
    fun provideCategoryDao(db: KhataDb) = db.categories()

    @Provides
    fun provideRecurringDao(db: KhataDb) = db.recurring()

    @Provides
    fun provideAccountDao(db: KhataDb) = db.accounts()

    @Provides
    @Singleton
    fun provideSettings(@ApplicationContext ctx: Context): DataStore<Preferences> =
        ctx.appSettings
}

/** Seed defaults on first launch from a coroutine scope. */
suspend fun seedCategories(db: KhataDb) {
    db.categories().seedDefaults(DEFAULT_CATEGORIES)
    if (db.accounts().count() == 0) {
        db.accounts().insertAll(DEFAULT_ACCOUNTS)
    }
}
