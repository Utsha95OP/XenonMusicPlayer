package app.symfonik.music.player.data.provider.subsonic

import com.google.gson.annotations.SerializedName

data class SubsonicResponseWrapper(
    @SerializedName("subsonic-response") val response: SubsonicResponse
)

data class SubsonicResponse(
    val status: String,
    val version: String,
    val error: SubsonicError?,
    val artists: ArtistsWrapper?,
    val albumList2: AlbumList2Wrapper?,
    val artist: ArtistDetail?,
    val album: AlbumDetail?,
    val playlists: PlaylistsWrapper?,
    val playlist: PlaylistDetail?,
    val searchResult3: SearchResult3?,
    val song: SubsonicSong?,
    val directory: Directory?
)

data class SubsonicError(val code: Int, val message: String)
data class ArtistsWrapper(val index: List<ArtistIndex>?)
data class ArtistIndex(val name: String, val artist: List<SubsonicArtist>?)
data class SubsonicArtist(val id: String, val name: String, val albumCount: Int?, val coverArt: String?)
data class AlbumList2Wrapper(val album: List<SubsonicAlbum>?)
data class SubsonicAlbum(
    val id: String, val name: String, val artist: String?, val artistId: String?,
    val coverArt: String?, val songCount: Int?, val duration: Int?, val year: Int?, val genre: String?,
    val created: String?
)
data class ArtistDetail(val id: String, val name: String, val album: List<SubsonicAlbum>?)
data class AlbumDetail(val id: String, val name: String, val artist: String?, val artistId: String?, val coverArt: String?, val year: Int?, val genre: String?, val song: List<SubsonicSong>?, val duration: Int?)
data class SubsonicSong(
    val id: String, val title: String, val artist: String?, val artistId: String?,
    val album: String?, val albumId: String?, val track: Int?, val discNumber: Int?,
    val duration: Int?, val year: Int?, val genre: String?, val coverArt: String?,
    val size: Long?, val bitRate: Int?, val suffix: String?, val contentType: String?,
    val path: String?, val playCount: Int?
)
data class PlaylistsWrapper(val playlist: List<SubsonicPlaylist>?)
data class SubsonicPlaylist(val id: String, val name: String, val comment: String?, val songCount: Int?, val duration: Int?, val coverArt: String?)
data class PlaylistDetail(val id: String, val name: String, val comment: String?, val entry: List<SubsonicSong>?)
data class SearchResult3(val song: List<SubsonicSong>?, val album: List<SubsonicAlbum>?, val artist: List<SubsonicArtist>?)
data class Directory(val id: String, val name: String, val child: List<SubsonicSong>?)
