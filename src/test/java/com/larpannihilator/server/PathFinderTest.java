package com.larpannihilator.server;

import com.larpannihilator.model.GameProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Tests PathFinder.clusterOverlap with a tiny hand-made catalog (no database).
// overlap(A, B) = sum over all games of min(share in A, share in B).
class PathFinderTest {

    private static final double DELTA = 0.0001;

    // cluster ids for the fake catalog
    private static final int COZY = 1;
    private static final int BUILDING = 2;
    private static final int HORROR = 3;
    private static final int RACING = 4;

    private PathFinder pathFinder;
    private Map<Integer, Map<Integer, Double>> overlap;

    @BeforeEach
    void setUp() {
        pathFinder = new PathFinder();

        Map<Integer, GameProfile> gProfiles = Map.of(
                // "Stardew": 60% Cozy, 40% Building
                101, new GameProfile(101, Map.of(COZY, 0.6, BUILDING, 0.4)),
                // "Valheim": 10% Cozy, 70% Building, 20% Horror
                102, new GameProfile(102, Map.of(COZY, 0.1, BUILDING, 0.7, HORROR, 0.2)),
                // a racing game that shares no cluster with anything else
                103, new GameProfile(103, Map.of(RACING, 1.0))
        );

        overlap = pathFinder.clusterOverlap(gProfiles);
    }

    @Test
    void cozyAndBuildingAddUpFromBothGames() {
        // Stardew min(0.6, 0.4) = 0.4, Valheim min(0.1, 0.7) = 0.1
        assertEquals(0.5, overlapOf(COZY, BUILDING), DELTA);
    }

    @Test
    void cozyAndHorrorOnlyCountValheim() {
        // Stardew has no Horror (min = 0), Valheim min(0.1, 0.2) = 0.1
        assertEquals(0.1, overlapOf(COZY, HORROR), DELTA);
    }

    @Test
    void overlapIsTheSameInBothDirections() {
        assertEquals(overlapOf(COZY, BUILDING), overlapOf(BUILDING, COZY), DELTA);
        assertEquals(overlapOf(BUILDING, HORROR), overlapOf(HORROR, BUILDING), DELTA);
    }

    @Test
    void aClusterIsNotLinkedToItself() {
        assertEquals(0.0, overlapOf(COZY, COZY), DELTA);
    }

    @Test
    void clustersWithNoSharedGameHaveNoOverlap() {
        assertEquals(0.0, overlapOf(RACING, COZY), DELTA);
        assertEquals(0.0, overlapOf(COZY, RACING), DELTA);
    }

    // Reads overlap A -> B, treating "no entry" the same as 0.0,
    // so the tests work whether the method leaves missing links out or stores 0.
    private double overlapOf(int a, int b) {
        return overlap.getOrDefault(a, Map.of()).getOrDefault(b, 0.0);
    }

    // ---------- shortestRoute ----------
    // These tests build the overlap map by hand (no GameProfiles needed).
    // distance(A, B) = 1 / overlap(A, B), so a bigger overlap is a shorter road.

    private static final int A = 1;
    private static final int B = 2;
    private static final int C = 3;
    private static final int D = 4;

    @Test
    void twoStrongStepsBeatOneWeakJump() {
        Map<Integer, Map<Integer, Double>> roads = new HashMap<>();
        link(roads, A, B, 0.5);   // distance 2
        link(roads, B, C, 0.5);   // distance 2
        link(roads, A, C, 0.1);   // distance 10

        // A -> B -> C costs 4, A -> C directly costs 10
        assertEquals(List.of(A, B, C), pathFinder.shortestRoute(roads, A, C));
    }

    @Test
    void strongDirectLinkWins() {
        Map<Integer, Map<Integer, Double>> roads = new HashMap<>();
        link(roads, A, B, 0.5);   // distance 2
        link(roads, B, C, 0.5);   // distance 2
        link(roads, A, C, 0.9);   // distance about 1.11

        // A -> C directly costs about 1.11, A -> B -> C costs 4
        assertEquals(List.of(A, C), pathFinder.shortestRoute(roads, A, C));
    }

    @Test
    void sameStartAndTargetIsAOneClusterRoute() {
        Map<Integer, Map<Integer, Double>> roads = new HashMap<>();
        link(roads, A, B, 0.5);

        assertEquals(List.of(A), pathFinder.shortestRoute(roads, A, A));
    }

    @Test
    void unreachableClusterHasNoRoute() {
        Map<Integer, Map<Integer, Double>> roads = new HashMap<>();
        link(roads, A, B, 0.5);
        link(roads, B, C, 0.5);
        // D has no roads at all

        List<Integer> route = pathFinder.shortestRoute(roads, A, D);
        assertTrue(route == null || route.isEmpty(),
                "Expected no route (null or empty list), got " + route);
    }

    @Test
    void routeWorksOnTheRealOverlapFromTheFakeCatalog() {
        // From setUp: Cozy-Building 0.5, Cozy-Horror 0.1, Building-Horror 0.2
        // Cozy -> Horror directly: 1 / 0.1 = 10
        // Cozy -> Building -> Horror: 1 / 0.5 + 1 / 0.2 = 2 + 5 = 7
        assertEquals(List.of(COZY, BUILDING, HORROR), pathFinder.shortestRoute(overlap, COZY, HORROR));
    }

    // Adds a road in both directions, like the real overlap map (which is symmetric).
    private void link(Map<Integer, Map<Integer, Double>> roads, int a, int b, double value) {
        roads.computeIfAbsent(a, k -> new HashMap<>()).put(b, value);
        roads.computeIfAbsent(b, k -> new HashMap<>()).put(a, value);
    }

    // ---------- pickBridgeGames ----------

    // builds a small fake catalog from (appId, profile) pairs
    private Map<Integer, GameProfile> bridgeCatalog(GameProfile... games) {
        Map<Integer, GameProfile> catalog = new HashMap<>();
        for (GameProfile game : games) {
            catalog.put(game.getAppId(), game);
        }
        return catalog;
    }

    @Test
    void bridgePicksBestMixedGame() {
        PathFinder finder = new PathFinder();
        Map<Integer, GameProfile> catalog = bridgeCatalog(
                new GameProfile(10, Map.of(1, 0.5, 2, 0.5)),   // mix 0.5
                new GameProfile(11, Map.of(1, 0.9, 2, 0.1)),   // mix 0.1
                new GameProfile(12, Map.of(3, 1.0)));          // mix 0

        List<Integer> bridges = finder.pickBridgeGames(List.of(1, 2), catalog, List.of(), 99);

        assertEquals(List.of(10), bridges);
    }

    @Test
    void bridgeSkipsOwnedGame() {
        PathFinder finder = new PathFinder();
        Map<Integer, GameProfile> catalog = bridgeCatalog(
                new GameProfile(10, Map.of(1, 0.5, 2, 0.5)),
                new GameProfile(11, Map.of(1, 0.9, 2, 0.1)));

        List<Integer> bridges = finder.pickBridgeGames(List.of(1, 2), catalog, List.of(10), 99);

        assertEquals(List.of(11), bridges);
    }

    @Test
    void bridgeSkipsTargetGame() {
        PathFinder finder = new PathFinder();
        Map<Integer, GameProfile> catalog = bridgeCatalog(
                new GameProfile(10, Map.of(1, 0.5, 2, 0.5)),
                new GameProfile(11, Map.of(1, 0.9, 2, 0.1)));

        List<Integer> bridges = finder.pickBridgeGames(List.of(1, 2), catalog, List.of(), 10);

        assertEquals(List.of(11), bridges);
    }

    @Test
    void bridgeSingleClusterRouteGivesEmptyList() {
        PathFinder finder = new PathFinder();
        Map<Integer, GameProfile> catalog = bridgeCatalog(
                new GameProfile(10, Map.of(1, 0.5, 2, 0.5)));

        List<Integer> bridges = finder.pickBridgeGames(List.of(1), catalog, List.of(), 99);

        assertTrue(bridges.isEmpty());
    }

    @Test
    void bridgeDoesNotReuseGame() {
        PathFinder finder = new PathFinder();
        Map<Integer, GameProfile> catalog = bridgeCatalog(
                new GameProfile(10, Map.of(1, 0.4, 2, 0.3, 3, 0.3)), // best for both steps (0.3)
                new GameProfile(11, Map.of(1, 0.8, 2, 0.2)),         // step 1 only (0.2)
                new GameProfile(12, Map.of(2, 0.2, 3, 0.8)));        // step 2 only (0.2)

        List<Integer> bridges = finder.pickBridgeGames(List.of(1, 2, 3), catalog, List.of(), 99);

        assertEquals(List.of(10, 12), bridges);
    }

    @Test
    void bridgeIsNullWhenNoGameMixesBothClusters() {
        PathFinder finder = new PathFinder();
        Map<Integer, GameProfile> catalog = bridgeCatalog(
                new GameProfile(10, Map.of(1, 1.0)),
                new GameProfile(11, Map.of(2, 1.0)));

        List<Integer> bridges = finder.pickBridgeGames(List.of(1, 2), catalog, List.of(), 99);

        assertEquals(1, bridges.size());
        assertNull(bridges.get(0));
    }

    // ---------- keepStrongest ----------
    @Test
    void strongestDropsWeakLinkOnBothSides() {
        PathFinder finder = new PathFinder();
        Map<Integer, Map<Integer, Double>> graph = new HashMap<>();
        link(graph, 1, 2, 5.0);
        link(graph, 1, 3, 4.0);
        link(graph, 1, 4, 1.0);   // weakest for 1, and 4 has two stronger links
        link(graph, 4, 2, 6.0);
        link(graph, 4, 3, 7.0);

        Map<Integer, Map<Integer, Double>> kept = finder.keepStrongest(graph, 2);

        assertTrue(kept.get(1).containsKey(2));
        assertTrue(kept.get(1).containsKey(3));
        assertFalse(kept.get(1).containsKey(4));
        assertFalse(kept.get(4).containsKey(1));
    }

    @Test
    void strongestKeepsLinkIfEitherSideWantsIt() {
        PathFinder finder = new PathFinder();
        Map<Integer, Map<Integer, Double>> graph = new HashMap<>();
        link(graph, 1, 2, 1.0);   // not in 1's top 2, but it's 2's only link
        link(graph, 1, 3, 5.0);
        link(graph, 1, 4, 6.0);

        Map<Integer, Map<Integer, Double>> kept = finder.keepStrongest(graph, 2);

        assertTrue(kept.get(1).containsKey(2));
        assertEquals(1.0, kept.get(2).get(1), DELTA);
    }

    @Test
    void strongestMakesRouteTakeDetour() {
        PathFinder finder = new PathFinder();
        Map<Integer, Map<Integer, Double>> graph = new HashMap<>();
        link(graph, 1, 2, 5.0);
        link(graph, 2, 3, 6.0);
        link(graph, 1, 3, 4.0);   // direct: 1/4 = 0.25, cheaper than 1/5 + 1/6 = 0.37

        assertEquals(List.of(1, 3), finder.shortestRoute(graph, 1, 3));

        Map<Integer, Map<Integer, Double>> kept = finder.keepStrongest(graph, 1);
        assertEquals(List.of(1, 2, 3), finder.shortestRoute(kept, 1, 3));
    }
}
