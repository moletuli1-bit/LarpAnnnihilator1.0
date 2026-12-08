package com.larpannihilator.server;

import com.larpannihilator.model.Game;
import com.larpannihilator.model.GameProfile;
import com.larpannihilator.model.GameScore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class RecommenderTest {

    private Recommender recommender;
    private Map<Integer, Double> player;
    private Map<Integer, GameProfile> profiles;
    private Map<Integer, Game> games;

    @BeforeEach
    void setUp() {
        recommender = new Recommender();

        // Player: 60% cluster 1, 40% cluster 2
        player = Map.of(1, 0.6, 2, 0.4);

        profiles = new HashMap<>();
        // 10: exactly the player's mix          -> expect 100
        profiles.put(10, new GameProfile(10, Map.of(1, 0.6, 2, 0.4)));
        // 20: all cluster 1                     -> expect 83
        profiles.put(20, new GameProfile(20, Map.of(1, 1.0)));
        // 30: all cluster 3 (player has none)   -> expect 0
        profiles.put(30, new GameProfile(30, Map.of(3, 1.0)));
        // 40: deliberately NO profile

        games = new HashMap<>();
        games.put(10, new Game(10, "Exact Match", "game", List.of()));
        games.put(20, new Game(20, "Pure Cluster One", "game", List.of()));
        games.put(30, new Game(30, "No Overlap", "game", List.of()));
        games.put(40, new Game(40, "No Profile", "game", List.of()));
    }

    // Finds the score for one app id in the result, or null if it isn't there
    private GameScore findScore(List<GameScore> scores, int appId) {
        for (GameScore s : scores) {
            if (s.getAppId() == appId) {
                return s;
            }
        }
        return null;
    }

    @Test
    void exactMatchScores100() {
        List<GameScore> result = recommender.rankGames(player, profiles, List.of(), games, Map.of());

        GameScore score = findScore(result, 10);
        assertNotNull(score);
        assertEquals(100, score.getMatchPercent());
    }

    @Test
    void noOverlapScores0() {
        List<GameScore> result = recommender.rankGames(player, profiles, List.of(), games, Map.of());

        GameScore score = findScore(result, 30);
        assertNotNull(score);
        assertEquals(0, score.getMatchPercent());
    }

    @Test
    void partialMatchScores83() {
        List<GameScore> result = recommender.rankGames(player, profiles, List.of(), games, Map.of());

        // cosine = 0.6 / (sqrt(0.52) * 1.0) = 0.832 -> 83
        GameScore score = findScore(result, 20);
        assertNotNull(score);
        assertEquals(83, score.getMatchPercent());
    }

    @Test
    void ownedGamesAreSkipped() {
        List<GameScore> result = recommender.rankGames(player, profiles, List.of(10), games, Map.of());

        assertNull(findScore(result, 10));
        assertEquals(2, result.size());   // only 20 and 30 left
    }

    @Test
    void sortedLeastLikelyFirst() {
        List<GameScore> result = recommender.rankGames(player, profiles, List.of(), games, Map.of());

        assertEquals(3, result.size());
        assertEquals(30, result.get(0).getAppId());   // 0%
        assertEquals(20, result.get(1).getAppId());   // 83%
        assertEquals(10, result.get(2).getAppId());   // 100%
    }

    @Test
    void gameWithoutProfileIsSkipped() {
        List<GameScore> result = recommender.rankGames(player, profiles, List.of(), games, Map.of());

        assertNull(findScore(result, 40));
    }
}