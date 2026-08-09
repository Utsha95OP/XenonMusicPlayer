package app.symfonik.music.player.data.local.db

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import app.symfonik.music.player.data.local.entity.Album
import app.symfonik.music.player.data.local.entity.Artist
import app.symfonik.music.player.data.local.entity.Genre
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.utils.LyricsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File

class MediaStoreScanner(private val context: Context) {

    data class ScanResult(
        val songs: List<Song>,
        val albums: List<Album>,
        val artists: List<Artist>,
        val genres: List<Genre>
    )

    suspend fun scanAll(): ScanResult = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val albumMap = mutableMapOf<String, MutableList<Song>>()
        val artistMap = mutableMapOf<String, MutableList<Song>>()
        val genreMap = mutableMapOf<String, Int>()

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ARTIST_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.GENRE,
            MediaStore.Audio.Media.BITRATE
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val artistIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST_ID)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val modifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                try {
                    val id = cursor.getLong(idCol)
                    val path = cursor.getString(dataCol) ?: continue
                    val file = File(path)
                    if (!file.exists()) continue

                    val title = cursor.getString(titleCol) ?: file.nameWithoutExtension
                    val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                    val album = cursor.getString(albumCol) ?: "Unknown Album"
                    val albumIdLong = cursor.getLong(albumIdCol)
                    val artistIdLong = if (artistIdCol != -1) cursor.getLong(artistIdCol) else 0L
                    val track = cursor.getInt(trackCol)
                    val year = cursor.getInt(yearCol).takeIf { it > 0 }
                    val duration = cursor.getLong(durationCol)
                    val mime = cursor.getString(mimeCol)
                    val size = cursor.getLong(sizeCol)
                    val added = cursor.getLong(addedCol) * 1000
                    val modified = cursor.getLong(modifiedCol) * 1000

                    // Try to read extended tags via jaudiotagger for ReplayGain, Lyrics, high-res info
                    var replayGainTrack: Float? = null
                    var replayGainAlbum: Float? = null
                    var embeddedLyrics: String? = null
                    var genreTag: String? = null
                    var bitRate: Int? = null
                    var sampleRate: Int? = null
                    var channels: Int? = null
                    try {
                        val audioFile = AudioFileIO.read(file)
                        val tag = audioFile.tag
                        if (tag != null) {
                            embeddedLyrics = tag.getFirst(FieldKey.LYRICS).takeIf { it.isNotBlank() }
                            genreTag = tag.getFirst(FieldKey.GENRE).takeIf { it.isNotBlank() }
                            replayGainTrack = tag.getFirst("REPLAYGAIN_TRACK_GAIN").takeIf { it.isNotBlank() }?.let { parseReplayGain(it) }
                            replayGainAlbum = tag.getFirst("REPLAYGAIN_ALBUM_GAIN").takeIf { it.isNotBlank() }?.let { parseReplayGain(it) }
                            // Detect lyrics unsynced tag
                            if (embeddedLyrics.isNullOrEmpty()) {
                                embeddedLyrics = tag.getFirst(FieldKey.LYRICS_UNSYNC).takeIf { it.isNotBlank() }
                            }
                        }
                        val header = audioFile.audioHeader
                        bitRate = header.bitRate.toInt().takeIf { it > 0 }
                        sampleRate = header.sampleRateAsNumber
                        channels = try { header.channels.toString().toInt() } catch (_: Exception) { null }
                    } catch (_: Exception) {
                        // ignore tag read failures
                    }

                    val artworkUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumIdLong).toString()

                    val songId = "local_$id"
                    val song = Song(
                        id = songId,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = "local_album_$albumIdLong",
                        artistId = "local_artist_$artistIdLong",
                        genre = genreTag,
                        track = track % 1000,
                        disc = track / 1000,
                        year = year,
                        durationMs = duration,
                        path = path,
                        mimeType = mime,
                        size = size,
                        dateAdded = added,
                        dateModified = modified,
                        bitrate = bitRate,
                        sampleRate = sampleRate,
                        channels = channels,
                        providerId = "local",
                        providerType = "LOCAL",
                        remoteId = id.toString(),
                        artworkUrl = artworkUri,
                        lyricsEmbedded = embeddedLyrics,
                        replayGainTrack = replayGainTrack,
                        replayGainAlbum = replayGainAlbum
                    )
                    songs.add(song)
                    albumMap.getOrPut(song.albumId) { mutableListOf() }.add(song)
                    artistMap.getOrPut(song.artistId) { mutableListOf() }.add(song)
                    genreTag?.let { g -> genreMap[g] = (genreMap[g] ?: 0) + 1 }

                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        val albums = albumMap.map { (albumId, songsInAlbum) ->
            val first = songsInAlbum.first()
            Album(
                id = albumId,
                name = first.album,
                artist = first.artist,
                artistId = first.artistId,
                year = first.year,
                genre = first.genre,
                songCount = songsInAlbum.size,
                durationMs = songsInAlbum.sumOf { it.durationMs },
                artworkPath = first.artworkUrl,
                providerId = "local",
                providerType = "LOCAL",
                remoteId = albumId.removePrefix("local_album_")
            )
        }

        val artists = artistMap.map { (artistId, songsByArtist) ->
            val first = songsByArtist.first()
            val albumCount = songsByArtist.distinctBy { it.albumId }.size
            Artist(
                id = artistId,
                name = first.artist,
                albumCount = albumCount,
                songCount = songsByArtist.size,
                artworkPath = null,
                providerId = "local",
                providerType = "LOCAL",
                remoteId = artistId.removePrefix("local_artist_")
            )
        }

        val genres = genreMap.map { (name, count) ->
            Genre(id = "genre_${name.hashCode()}", name = name, songCount = count)
        }

        ScanResult(songs, albums, artists, genres)
    }

    private fun parseReplayGain(input: String): Float? {
        return try {
            input.replace(" dB", "").trim().toFloat()
        } catch (_: Exception) { null }
    }
}
