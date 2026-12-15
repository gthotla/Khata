package com.example.khata.di

import android.content.Context
import com.example.khata.data.ContactsReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ReaderModule {
    @Provides
    @Singleton
    fun provideContactsReader(@ApplicationContext ctx: Context): ContactsReader =
        ContactsReader(ctx.contentResolver)
}
