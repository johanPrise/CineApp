package fr.esgi.cineapp.data.remote

import fr.esgi.cineapp.data.remote.dto.GenreDto
import fr.esgi.cineapp.data.remote.dto.VideoDto
import fr.esgi.cineapp.data.remote.dto.VideoResponseDto
import org.junit.Assert.assertEquals
import org.junit.Test

class TmdbDtoDefaultsTest {

    @Test
    fun genreDto_missingName_usesEmptyString() {
        assertEquals("", GenreDto(id = 28).name)
    }

    @Test
    fun videoResponseDto_missingResults_usesEmptyList() {
        assertEquals(emptyList<VideoDto>(), VideoResponseDto().results)
    }
}
