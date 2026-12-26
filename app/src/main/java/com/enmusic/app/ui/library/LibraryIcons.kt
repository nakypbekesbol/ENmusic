package com.enmusic.app.ui.library

// Значки и названия категорий перенесены из HTML (viewBox 24 x 24)
data class Shape(
    val path: String,
    val fill: Long? = null,
    val stroke: Long? = null,
    val width: Float = 0f,
    val alpha: Float = 1f
)

data class Category(
    val id: String,
    val label: String,
    val rotated: Boolean = false,
    val shapes: List<Shape>
)

val DefaultVisible = setOf("all", "folders", "folders_tree", "albums", "artists", "album_artists", "genres", "years", "composers", "playlists", "queue", "most_played", "high_rated", "low_rated", "recently_played", "recently_added", "long")

val Categories = listOf(
    Category("all", "Все треки", shapes = listOf(
            Shape("M8.5 6.2c0-.8.5-1.400 1.300-1.6l9-2c1-.2 1.900.5 1.900 1.500V7L8.500 10Z", fill = 0xFF8F3B4C, alpha = 0.4f),
            Shape("M9.500 17V7M19.700 15V6", stroke = 0xFF8F3B4C, width = 2f, alpha = 0.4f),
            Shape("M3 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0Z", fill = 0xFFD95F76),
            Shape("M13.5 15.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0Z", fill = 0xFFD95F76)
        )
    ),
    Category("folders", "Папки", shapes = listOf(
            Shape("M2.500 7.500C2.500 5.300 4 4 6 4h2.600c.9 0 1.600.3 2.200 1l1.200 1.400h6c2.200 0 3.500 1.400 3.500 3.600v6c0 2.500-1.500 4-4 4h-11c-2.500 0-4-1.500-4-4Z", fill = 0xFF8C6D38, alpha = 0.4f),
            Shape("M7 15.500h6", stroke = 0xFFD6AB5A, width = 2f)
        )
    ),
    Category("folders_tree", "Папки (иерархия)", shapes = listOf(
            Shape("M5 2.5h5a2 2 0 0 1 2 2v2.5a2 2 0 0 1 -2 2h-5a2 2 0 0 1 -2 -2v-2.5a2 2 0 0 1 2 -2Z", fill = 0xFFCF9C55),
            Shape("M6.500 11.500v5.500c0 1 .5 1.500 1.500 1.500h2.500M6.500 12.500h4", stroke = 0xFF876332, width = 2f, alpha = 0.4f),
            Shape("M14.2 10h5.1a1.7 1.7 0 0 1 1.7 1.7v1.6a1.7 1.7 0 0 1 -1.7 1.7h-5.1a1.7 1.7 0 0 1 -1.7 -1.7v-1.6a1.7 1.7 0 0 1 1.7 -1.7Z", fill = 0xFF876332, alpha = 0.4f),
            Shape("M14.2 16.5h5.1a1.7 1.7 0 0 1 1.7 1.7v1.6a1.7 1.7 0 0 1 -1.7 1.7h-5.1a1.7 1.7 0 0 1 -1.7 -1.7v-1.6a1.7 1.7 0 0 1 1.7 -1.7Z", fill = 0xFFCF9C55)
        )
    ),
    Category("albums", "Альбомы", shapes = listOf(
            Shape("M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z", fill = 0xFF475D91, alpha = 0.4f),
            Shape("M8.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0Z", fill = 0xFF7492D9),
            Shape("M6 11a6 6 0 0 1 5-5", stroke = 0xFF7492D9, width = 2f)
        )
    ),
    Category("artists", "Исполнители", shapes = listOf(
            Shape("M12 2.5h0a3.5 3.5 0 0 1 3.5 3.5v5a3.5 3.5 0 0 1 -3.5 3.5h-0a3.5 3.5 0 0 1 -3.5 -3.5v-5a3.5 3.5 0 0 1 3.5 -3.5Z", fill = 0xFF387275, alpha = 0.4f),
            Shape("M5 11.500a7 7 0 0 0 14 0M12 18.500V21.500", stroke = 0xFF5DB5B8, width = 2f)
        )
    ),
    Category("album_artists", "Исполнители альбома", shapes = listOf(
            Shape("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", fill = 0xFF3E678C, alpha = 0.4f),
            Shape("M8.6 9a3.4 3.4 0 1 0 6.8 0a3.4 3.4 0 1 0 -6.8 0Z", fill = 0xFF6BA3D4),
            Shape("M6 18.500c1-6.500 11-6.500 12 0-3.5 3-8.5 3-12 0Z", fill = 0xFF6BA3D4)
        )
    ),
    Category("albums_by_artist", "Альбомы по исполнителю", shapes = listOf(
            Shape("M7.5 3h6a4.5 4.5 0 0 1 4.5 4.5v6a4.5 4.5 0 0 1 -4.5 4.5h-6a4.5 4.5 0 0 1 -4.5 -4.5v-6a4.5 4.5 0 0 1 4.5 -4.5Z", fill = 0xFF51548F, alpha = 0.4f),
            Shape("M13.5 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", fill = 0xFF8488D6),
            Shape("M11 20.500c0-6 11-6 11 0 0 1.500-11 1.500-11 0Z", fill = 0xFF8488D6)
        )
    ),
    Category("genres", "Жанры", shapes = listOf(
            Shape("M5.8 3h2.4a2.8 2.8 0 0 1 2.8 2.8v2.4a2.8 2.8 0 0 1 -2.8 2.8h-2.4a2.8 2.8 0 0 1 -2.8 -2.8v-2.4a2.8 2.8 0 0 1 2.8 -2.8Z", fill = 0xFF65B878),
            Shape("M17 3h0a4 4 0 0 1 4 4v0a4 4 0 0 1 -4 4h-0a4 4 0 0 1 -4 -4v-0a4 4 0 0 1 4 -4Z", fill = 0xFF3B7549, alpha = 0.4f),
            Shape("M7 13h0a4 4 0 0 1 4 4v0a4 4 0 0 1 -4 4h-0a4 4 0 0 1 -4 -4v-0a4 4 0 0 1 4 -4Z", fill = 0xFF3B7549, alpha = 0.4f),
            Shape("M15.8 13h2.4a2.8 2.8 0 0 1 2.8 2.8v2.4a2.8 2.8 0 0 1 -2.8 2.8h-2.4a2.8 2.8 0 0 1 -2.8 -2.8v-2.4a2.8 2.8 0 0 1 2.8 -2.8Z", fill = 0xFF3B7549, alpha = 0.4f)
        )
    ),
    Category("years", "Годы", shapes = listOf(
            Shape("M8 4.5h8a5 5 0 0 1 5 5v7a5 5 0 0 1 -5 5h-8a5 5 0 0 1 -5 -5v-7a5 5 0 0 1 5 -5Z", fill = 0xFF827134, alpha = 0.4f),
            Shape("M8 2.500v4M16 2.500v4", stroke = 0xFFC9B159, width = 2f),
            Shape("M7.500 11.500h9", stroke = 0xFFC9B159, width = 2f),
            Shape("M7.1 16a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0Z", fill = 0xFFC9B159)
        )
    ),
    Category("composers", "Композиторы", shapes = listOf(
            Shape("M12.500 5.500 18.500 11.500l-2.300 6.200L4 20l2.300-12.200Z", fill = 0xFF604C8A, alpha = 0.4f),
            Shape("M4.500 19.500 10 14M14.500 3.500l6 6", stroke = 0xFF9B7ED4, width = 2f),
            Shape("M9.1 13a1.9 1.9 0 1 0 3.8 0a1.9 1.9 0 1 0 -3.8 0Z", fill = 0xFF9B7ED4)
        )
    ),
    Category("playlists", "Плейлисты", shapes = listOf(
            Shape("M3.500 6h15", stroke = 0xFF8A4B38, width = 2f, alpha = 0.4f),
            Shape("M3.500 12h8M3.500 18h6", stroke = 0xFFD47A5E, width = 2f),
            Shape("M15.500 13.500v5l4.500-2.500Z", fill = 0xFFD47A5E, stroke = 0xFFD47A5E, width = 2.6f)
        )
    ),
    Category("queue", "Очередь", shapes = listOf(
            Shape("M3.500 6h15", stroke = 0xFF3D6982, width = 2f, alpha = 0.4f),
            Shape("M3.500 12h8M3.500 18h6", stroke = 0xFF65A6C9, width = 2f),
            Shape("M13.8 18a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0Z", fill = 0xFF65A6C9),
            Shape("M17.3 18v-7l2.7 1.2", stroke = 0xFF65A6C9, width = 1.7f)
        )
    ),
    Category("most_played", "Часто воспр.", shapes = listOf(
            Shape("M5.5 12h0a2 2 0 0 1 2 2v5a2 2 0 0 1 -2 2h-0a2 2 0 0 1 -2 -2v-5a2 2 0 0 1 2 -2Z", fill = 0xFF824371, alpha = 0.4f),
            Shape("M12 3h0a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-0a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z", fill = 0xFFC96EB0),
            Shape("M18.5 8h0a2 2 0 0 1 2 2v9a2 2 0 0 1 -2 2h-0a2 2 0 0 1 -2 -2v-9a2 2 0 0 1 2 -2Z", fill = 0xFF824371, alpha = 0.4f)
        )
    ),
    Category("high_rated", "Высоко оцененные", shapes = listOf(
            Shape("M4.1 10h0.8a1.6 1.6 0 0 1 1.6 1.6v7.8a1.6 1.6 0 0 1 -1.6 1.6h-0.8a1.6 1.6 0 0 1 -1.6 -1.6v-7.8a1.6 1.6 0 0 1 1.6 -1.6Z", fill = 0xFF417D4A, alpha = 0.4f),
            Shape("M8 10.800c1.800-1.500 3-3.800 3.400-6.300.2-1.200 1-1.800 2-1.600 1.500.3 2.300 1.600 2 3.400L14.900 9h3.900c1.900 0 3 1.600 2.600 3.400l-1.400 6c-.4 1.700-1.700 2.600-3.400 2.600H8Z", fill = 0xFF6BBF78)
        )
    ),
    Category("low_rated", "Низко оцененные", rotated = true, shapes = listOf(
            Shape("M4.1 10h0.8a1.6 1.6 0 0 1 1.6 1.6v7.8a1.6 1.6 0 0 1 -1.6 1.6h-0.8a1.6 1.6 0 0 1 -1.6 -1.6v-7.8a1.6 1.6 0 0 1 1.6 -1.6Z", fill = 0xFF823C3C, alpha = 0.4f),
            Shape("M8 10.800c1.800-1.500 3-3.800 3.400-6.300.2-1.200 1-1.800 2-1.600 1.500.3 2.300 1.600 2 3.400L14.900 9h3.900c1.900 0 3 1.600 2.600 3.400l-1.400 6c-.4 1.700-1.700 2.600-3.400 2.600H8Z", fill = 0xFFC96565)
        )
    ),
    Category("recently_played", "Недавно воспр.", shapes = listOf(
            Shape("M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z", fill = 0xFF366F75, alpha = 0.4f),
            Shape("M10 8.500v7l5.500-3.500Z", fill = 0xFF5CB0B8, stroke = 0xFF5CB0B8, width = 2.6f)
        )
    ),
    Category("recently_added", "Недавно добав.", shapes = listOf(
            Shape("M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z", fill = 0xFFFFFFFF, alpha = 0.4f),
            Shape("M12 8v8M8 12h8", stroke = 0xFFFFFFFF, width = 2f)
        )
    ),
    Category("long", "Длинные", shapes = listOf(
            Shape("M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z", fill = 0xFFFFFFFF, alpha = 0.4f),
            Shape("M12 7.500V12l3 2", stroke = 0xFFFFFFFF, width = 2f)
        )
    )
)
