package com.example.regina_app.di

import com.example.regina_app.data.repository.CollectionRepositoryImpl
import com.example.regina_app.data.repository.MoodRepositoryImpl
import com.example.regina_app.data.repository.ThoughtRepositoryImpl
import com.example.regina_app.domain.repository.CollectionRepository
import com.example.regina_app.domain.repository.MoodRepository
import com.example.regina_app.domain.repository.ThoughtRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindThoughtRepository(
        impl: ThoughtRepositoryImpl
    ): ThoughtRepository

    @Binds
    @Singleton
    abstract fun bindCollectionRepository(
        impl: CollectionRepositoryImpl
    ): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindMoodRepository(
        impl: MoodRepositoryImpl
    ): MoodRepository

    @Binds
    @Singleton
    abstract fun bindDainsleifRepository(
        impl: com.example.regina_app.data.repository.DainsleifRepositoryImpl
    ): com.example.regina_app.domain.repository.DainsleifRepository
}
