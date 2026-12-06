package com.larpannihilator.server;

import com.larpannihilator.model.GameProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GenreAnalyzerTest {

    // How far apart two decimals may be and still count as equal
    private static final double DELTA = 0.0001;

    private GenreAnalyzer analyzer;
    private Map<Integer, GameProfile> catalog;

    @BeforeEach
    void setUp() {
        analyzer = new GenreAnalyzer();

        catalog = new HashMap<>();
        // Game A (made up): cluster 2 = 0.6, cluster 7 = 0.4
        catalog.put(10, new GameProfile(10, Map.of(2, 0.6, 7, 0.4)));
        // Game B (made up): cluster 2 = 0.2, cluster 5 = 0.8
        catalog.put(20, new GameProfile(20, Map.of(2, 0.2, 5, 0.8)));
        // Stardew Valley, real numbers from our database
        catalog.put(413150, new GameProfile(413150,
                Map.of(2, 0.46, 7, 0.28, 5, 0.14, 6, 0.08, 4, 0.04)));
    }

    @Test
    void singleGameGivesThatGamesProfile() {
        Map<Integer, Double> result = analyzer.calculateGenreTaste(List.of(413150), catalog);

        assertEquals(5, result.size());
        assertEquals(0.46, result.get(2), DELTA);
        assertEquals(0.28, result.get(7), DELTA);
        assertEquals(0.14, result.get(5), DELTA);
        assertEquals(0.08, result.get(6), DELTA);
        assertEquals(0.04, result.get(4), DELTA);
    }

    @Test
    void twoGamesAreAveraged() {
        Map<Integer, Double> result = analyzer.calculateGenreTaste(List.of(10, 20), catalog);

        assertEquals(3, result.size());
        assertEquals(0.4, result.get(2), DELTA);  // (0.6 + 0.2) / 2
        assertEquals(0.2, result.get(7), DELTA);  // (0.4 + 0.0) / 2
        assertEquals(0.4, result.get(5), DELTA);  // (0.0 + 0.8) / 2
    }

    @Test
    void gameNotInCatalogGivesNull() {
        Map<Integer, Double> result = analyzer.calculateGenreTaste(List.of(999), catalog);

        assertNull(result);
    }

    @Test
    void unknownGameIsSkipped() {
        Map<Integer, Double> result = analyzer.calculateGenreTaste(List.of(10, 999), catalog);

        assertEquals(2, result.size());
        assertEquals(0.6, result.get(2), DELTA);
        assertEquals(0.4, result.get(7), DELTA);
    }

    @Test
    void emptyOwnedListGivesNull() {
        Map<Integer, Double> result = analyzer.calculateGenreTaste(List.of(), catalog);

        assertNull(result);
    }
}