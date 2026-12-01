package me.nooteen.app

import android.app.Application
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import me.nooteen.domain.PreferencesRepository
import me.nooteen.storage.LocalPreferences
import me.nooteen.storage.LocalDatabase
import me.nooteen.storage.PrivateRecordStore
import me.nooteen.storage.RecordCipher

@HiltAndroidApp
class NooteenApplication : Application()

@Module
@InstallIn(SingletonComponent::class)
object FoundationModule {
    @Provides @Singleton fun preferences(@ApplicationContext context: Context): PreferencesRepository =
        LocalPreferences(context)
    @Provides @Singleton fun database(@ApplicationContext context: Context): LocalDatabase = LocalDatabase.open(context)
    @Provides @Singleton fun privateRecords(database: LocalDatabase): PrivateRecordStore =
        PrivateRecordStore(database.records(), RecordCipher())
}
