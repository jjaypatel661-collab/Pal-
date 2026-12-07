package com.example.data.local

import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.MediaSourceType

object MediaCatalogSeeder {

    fun initialStreams(): List<MediaItemEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            MediaItemEntity(
                id = "stream_tears_of_steel",
                title = "Tears of Steel",
                subtitle = "Sci-Fi Feature • Blender Studio • 1080p MP4",
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                artworkUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
                kind = MediaKind.VIDEO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "video/mp4",
                qualityBadge = "1080p HD",
                durationMs = 734_000L,
                isFeaturedCatalog = true,
                addedAt = now - 1000
            ),
            MediaItemEntity(
                id = "stream_sintel",
                title = "Sintel",
                subtitle = "Fantasy Cinema • Durian Open Movie • 1080p MP4",
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                artworkUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
                kind = MediaKind.VIDEO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "video/mp4",
                qualityBadge = "1080p HD",
                durationMs = 888_000L,
                isFeaturedCatalog = true,
                addedAt = now - 2000
            ),
            MediaItemEntity(
                id = "stream_big_buck_bunny",
                title = "Big Buck Bunny",
                subtitle = "Animation Showcase • High Bitrate MP4",
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                artworkUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
                kind = MediaKind.VIDEO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "video/mp4",
                qualityBadge = "1080p 60fps",
                durationMs = 596_000L,
                isFeaturedCatalog = true,
                addedAt = now - 3000
            ),
            MediaItemEntity(
                id = "stream_elephants_dream",
                title = "Elephants Dream",
                subtitle = "Surreal Short Film • Open Movie MP4",
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                artworkUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
                kind = MediaKind.VIDEO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "video/mp4",
                qualityBadge = "HD MP4",
                durationMs = 653_000L,
                isFeaturedCatalog = true,
                addedAt = now - 4000
            ),
            MediaItemEntity(
                id = "stream_hls_adaptive",
                title = "Adaptive Cinema Stream (HLS)",
                subtitle = "Multi-Track Audio & Subtitles • fMP4 HLS",
                uri = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                artworkUrl = null,
                kind = MediaKind.VIDEO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "application/x-mpegURL",
                qualityBadge = "HLS ADAPTIVE",
                durationMs = 600_000L,
                isFeaturedCatalog = true,
                addedAt = now - 5000
            ),
            MediaItemEntity(
                id = "stream_mp3_midnight_pulse",
                title = "Midnight Pulse (Studio Mix)",
                subtitle = "SoundHelix Audio • 320kbps MP3",
                uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                artworkUrl = null,
                kind = MediaKind.AUDIO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "audio/mpeg",
                qualityBadge = "MP3 320K",
                durationMs = 372_000L,
                isFeaturedCatalog = true,
                addedAt = now - 6000
            ),
            MediaItemEntity(
                id = "stream_mp3_neon_horizon",
                title = "Neon Horizon (Bass Test)",
                subtitle = "SoundHelix Audio • Hi-Fi MP3",
                uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                artworkUrl = null,
                kind = MediaKind.AUDIO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "audio/mpeg",
                qualityBadge = "MP3 HI-FI",
                durationMs = 425_000L,
                isFeaturedCatalog = true,
                addedAt = now - 7000
            ),
            MediaItemEntity(
                id = "stream_mp3_cinema_theme",
                title = "Atmospheric Overture",
                subtitle = "SoundHelix Audio • Stereo MP3",
                uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
                artworkUrl = null,
                kind = MediaKind.AUDIO,
                sourceType = MediaSourceType.STREAM,
                mimeType = "audio/mpeg",
                qualityBadge = "MP3",
                durationMs = 340_000L,
                isFeaturedCatalog = true,
                addedAt = now - 8000
            )
        )
    }
}
