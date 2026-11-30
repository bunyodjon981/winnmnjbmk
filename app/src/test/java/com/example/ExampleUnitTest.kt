package com.example

import com.example.model.GameCatalog
import com.example.model.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun catalog_hasAll20UniqueGames() {
        assertEquals(20, GameCatalog.allGames.size)
        assertEquals(GameId.entries.size, GameCatalog.allGames.map { it.id }.toSet().size)
        assertTrue(GameCatalog.allGames.all { it.titleUz.isNotBlank() && it.descriptionUz.isNotBlank() })
    }
}
