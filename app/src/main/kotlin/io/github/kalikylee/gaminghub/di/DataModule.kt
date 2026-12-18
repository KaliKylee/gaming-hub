package io.github.kalikylee.gaminghub.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.kalikylee.gaminghub.data.apps.AndroidGameLauncher
import io.github.kalikylee.gaminghub.data.apps.PackageManagerAppIdentityReader
import io.github.kalikylee.gaminghub.data.apps.PackageManagerInstalledApps
import io.github.kalikylee.gaminghub.data.catalog.AssetBundledCatalogSource
import io.github.kalikylee.gaminghub.data.catalog.AssetCatalogKeyProvider
import io.github.kalikylee.gaminghub.data.catalog.FileRemoteCatalogStore
import io.github.kalikylee.gaminghub.data.catalog.HttpCatalogDownloader
import io.github.kalikylee.gaminghub.data.db.CategoryDao
import io.github.kalikylee.gaminghub.data.db.GameDao
import io.github.kalikylee.gaminghub.data.db.GamingHubDatabase
import io.github.kalikylee.gaminghub.data.prefs.DataStoreSettingsRepository
import io.github.kalikylee.gaminghub.data.repository.RoomCategoryRepository
import io.github.kalikylee.gaminghub.data.repository.RoomGameRepository
import io.github.kalikylee.gaminghub.domain.classify.AppIdentityReader
import io.github.kalikylee.gaminghub.domain.classify.BundledCatalogSource
import io.github.kalikylee.gaminghub.domain.classify.CatalogDownloader
import io.github.kalikylee.gaminghub.domain.classify.CatalogJson
import io.github.kalikylee.gaminghub.domain.classify.CatalogKeyProvider
import io.github.kalikylee.gaminghub.domain.classify.CatalogParser
import io.github.kalikylee.gaminghub.domain.classify.CatalogRepository
import io.github.kalikylee.gaminghub.domain.classify.LayeredCatalogRepository
import io.github.kalikylee.gaminghub.domain.classify.RemoteCatalogStore
import io.github.kalikylee.gaminghub.domain.repository.CategoryRepository
import io.github.kalikylee.gaminghub.domain.repository.GameLauncher
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import io.github.kalikylee.gaminghub.domain.repository.InstalledAppsRepository
import io.github.kalikylee.gaminghub.domain.repository.SettingsRepository
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GamingHubDatabase =
        Room.databaseBuilder<GamingHubDatabase>(context, "gaming_hub.db")
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()

    @Provides
    fun provideGameDao(database: GamingHubDatabase): GameDao = database.gameDao()

    @Provides
    fun provideCategoryDao(database: GamingHubDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideCatalogParser(): CatalogParser = CatalogJson

    // Só pode existir uma instância do DataStore por arquivo.
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindGameRepository(impl: RoomGameRepository): GameRepository

    @Binds
    abstract fun bindCategoryRepository(impl: RoomCategoryRepository): CategoryRepository

    @Binds
    abstract fun bindInstalledAppsRepository(impl: PackageManagerInstalledApps): InstalledAppsRepository

    @Binds
    abstract fun bindGameLauncher(impl: AndroidGameLauncher): GameLauncher

    // LayeredCatalogRepository já é @Singleton (guarda o catálogo em uso e avisa quando muda).
    @Binds
    abstract fun bindCatalogRepository(impl: LayeredCatalogRepository): CatalogRepository

    @Binds
    abstract fun bindBundledCatalogSource(impl: AssetBundledCatalogSource): BundledCatalogSource

    @Binds
    abstract fun bindCatalogKeyProvider(impl: AssetCatalogKeyProvider): CatalogKeyProvider

    @Binds
    abstract fun bindRemoteCatalogStore(impl: FileRemoteCatalogStore): RemoteCatalogStore

    @Binds
    abstract fun bindCatalogDownloader(impl: HttpCatalogDownloader): CatalogDownloader

    @Binds
    @Singleton
    abstract fun bindAppIdentityReader(impl: PackageManagerAppIdentityReader): AppIdentityReader

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository
}
