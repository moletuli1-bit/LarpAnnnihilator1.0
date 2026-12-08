package com.larpannihilator.server;

import com.larpannihilator.model.GameProfile;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class PathFinderTest {
    private static final double DELTA = 0.0001;
    private final PathFinder finder = new PathFinder();

    // builds a small fake catalog of tag profiles
    private Map<Integer, GameProfile> catalog(GameProfile... games) {
        Map<Integer, GameProfile> profiles = new HashMap<>();
        for (GameProfile game : games) {
            profiles.put(game.getAppId(), game);
        }
        return profiles;
    }

    // ---------- cosine ----------

    @Test
    void cosineSameProfileIsOne() {
        assertEquals(1.0, finder.cosine(Map.of(1, 0.6, 2, 0.4), Map.of(1, 0.6, 2, 0.4)), DELTA);
    }

    @Test
    void cosineNoSharedTagsIsZero() {
        assertEquals(0.0, finder.cosine(Map.of(1, 1.0), Map.of(2, 1.0)), DELTA);
    }

    @Test
    void cosineKnownValue() {
        // (1*1) / (1 * sqrt(2)) = 0.7071
        assertEquals(0.7071, finder.cosine(Map.of(1, 1.0), Map.of(1, 1.0, 2, 1.0)), DELTA);
    }

    @Test
    void cosineEmptyIsZero() {
        assertEquals(0.0, finder.cosine(Map.of(), Map.of(1, 1.0)), DELTA);
    }

    // ---------- stepStones ----------
    // player likes tag 1 only, target is tag 2 only

    @Test
    void stonesMoveFromPlayerTowardTarget() {
        Map<Integer, GameProfile> profiles = catalog(
                new GameProfile(10, Map.of(1, 0.8, 2, 0.2)),
                new GameProfile(11, Map.of(1, 0.5, 2, 0.5)),
                new GameProfile(12, Map.of(1, 0.2, 2, 0.8)));

        List<Integer> path = finder.stepStones(Map.of(1, 1.0), Map.of(2, 1.0),
                profiles, List.of(), 99, 3);

        assertEquals(List.of(10, 11, 12), path);
    }

    @Test
    void stonesSkipOwnedAndTarget() {
        Map<Integer, GameProfile> profiles = catalog(
                new GameProfile(10, Map.of(1, 0.8, 2, 0.2)),
                new GameProfile(11, Map.of(1, 0.5, 2, 0.5)),
                new GameProfile(12, Map.of(1, 0.2, 2, 0.8)));

        // one step at 50/50: 11 would be perfect, but it's the target; 10 is owned
        List<Integer> path = finder.stepStones(Map.of(1, 1.0), Map.of(2, 1.0),
                profiles, List.of(10), 11, 1);

        assertEquals(List.of(12), path);
    }

    @Test
    void stonesNeverRepeatAndStopWhenGamesRunOut() {
        Map<Integer, GameProfile> profiles = catalog(
                new GameProfile(10, Map.of(1, 0.8, 2, 0.2)),
                new GameProfile(11, Map.of(1, 0.5, 2, 0.5)));

        List<Integer> path = finder.stepStones(Map.of(1, 1.0), Map.of(2, 1.0),
                profiles, List.of(), 99, 3);

        assertEquals(List.of(10, 11), path);
    }

    @Test
    void stonesPreferGameNearGoalOverBestBlendMatch() {
        // one step: goal = 0.5 like the target (band 0.4-0.6)
        // 20: a perfect match for the 50/50 blend, but 0.71 like the target (outside the band)
        // 21: slightly worse blend match (0.97), but exactly 0.5 like the target
        Map<Integer, GameProfile> profiles = catalog(
                new GameProfile(20, Map.of(1, 0.5, 2, 0.5)),
                new GameProfile(21, Map.of(1, 0.634, 2, 0.366)));

        List<Integer> path = finder.stepStones(Map.of(1, 1.0), Map.of(2, 1.0),
                profiles, List.of(), 99, 1);

        assertEquals(List.of(21), path);
    }

    @Test
    void stonesFallBackToGameNearestGoal() {
        // one step: goal = 0.5; neither game is within the band
        // 10 is 0.24 like the target (gap 0.26), 12 is 0.97 (gap 0.47)
        Map<Integer, GameProfile> profiles = catalog(
                new GameProfile(10, Map.of(1, 0.8, 2, 0.2)),
                new GameProfile(12, Map.of(1, 0.2, 2, 0.8)));

        List<Integer> path = finder.stepStones(Map.of(1, 1.0), Map.of(2, 1.0),
                profiles, List.of(), 99, 1);

        assertEquals(List.of(10), path);
    }
}