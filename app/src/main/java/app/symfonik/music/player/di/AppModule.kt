package app.symfonik.music.player.di

import android.content.Context
import androidx.room.Room
import app.symfonik.music.player.data.local.dao.*
import app.symfonik.music.player.data.local.db.AppDatabase
import app.symfonik.music.player.data.local.db.MediaStoreScanner
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.data.preferences.SettingsDataStore
import app.symfonik.music.player.playback.AudioEffectsManager
import app.symfonik.music.player.playback.PlayerManager
import app.symfonik.music.player.playback.QueueManager
import app.symfonik.music.player.playback.SleepTimerManager
import app.symfonik.music.player.cast.CastManager
import app.symfonik.music.player.cast.UpnpRendererDiscover
import app.symfonik.music.player.cast.KodiCast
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
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "xenon_music.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides fun provideSongDao(db: AppDatabase): SongDao = db.songDao()
    @Provides fun provideAlbumDao(db: AppDatabase): AlbumDao = db.albumDao()
    @Provides fun provideArtistDao(db: AppDatabase): ArtistDao = db.artistDao()
    @Provides fun providePlaylistDao(db: AppDatabase): PlaylistDao = db.playlistDao()
    @Provides fun provideGenreDao(db: AppDatabase): GenreDao = db.genreDao()
    @Provides fun provideProviderDao(db: AppDatabase): ProviderDao = db.providerDao()
    @Provides fun provideQueueDao(db: AppDatabase): QueueDao = db.queueDao()
    @Provides fun provideLyricsDao(db: AppDatabase): LyricsDao = db.lyricsDao()
    @Provides fun providePlayHistoryDao(db: AppDatabase): PlayHistoryDao = db.playHistoryDao()

    @Provides
    @Singleton
    fun provideMediaStoreScanner(@ApplicationContext context: Context): MediaStoreScanner = MediaStoreScanner(context)

    @Provides
    @Singleton
    fun provideSettings(@ApplicationContext context: Context): SettingsDataStore = SettingsDataStore(context)

    @Provides
    @Singleton
    fun provideAudioEffectsManager(settings: SettingsDataStore): AudioEffectsManager = AudioEffectsManager(settings)

    @Provides
    @Singleton
    fun provideQueueManager(): QueueManager = QueueManager()

    @Provides
    @Singleton
    fun provideSleepTimerManager(): SleepTimerManager = SleepTimerManager()

    @Provides
    @Singleton
    fun providePlayerManager(
        @ApplicationContext context: Context,
        repository: MusicRepository,
        effects: AudioEffectsManager
    ): PlayerManager = PlayerManager(context, repository, effects)

    @Provides
    @Singleton
    fun provideUpnpDiscover(@ApplicationContext context: Context): UpnpRendererDiscover = UpnpRendererDiscover(context)

    @Provides
    @Singleton
    fun provideKodiCast(@ApplicationContext context: Context): KodiCast = KodiCast(context)

    @Provides
    @Singleton
    fun provideCastManager(
        @ApplicationContext context: Context,
        upnp: UpnpRendererDiscover,
        kodi: KodiCast
    ): CastManager = CastManager(context, upnp, kodi)
}
