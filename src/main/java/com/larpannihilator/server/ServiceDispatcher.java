package com.larpannihilator.server;

import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.contracts.IQuestionBank;
import com.larpannihilator.dataaccess.SteamHandler;
import com.larpannihilator.model.*;
import io.javalin.http.Context;

import java.util.*;

public class ServiceDispatcher {
    //Goal/Job: receive every request made by the browser/localhost and handle them in here.
    //          Communicate back to browser

    private final IGameCatalog gameCatalog;
    private final SteamHandler steamHandler;
    private final GenreAnalyzer genreAnalyzer;
    private final Recommender recommender;
    private final IQuestionBank questionBank;
    private final PathFinder pathFinder;

    private static final int PAGE_SIZE = 20;
    private static final int PATH_NEIGHBORS = 10;   // links kept per cluster; smaller = longer paths

    public ServiceDispatcher(IGameCatalog gameCatalog, SteamHandler steamHandler, GenreAnalyzer genreAnalyzer,
                             Recommender recommender, IQuestionBank questions, PathFinder pathFinder) {
        this.gameCatalog = gameCatalog;
        this.steamHandler = steamHandler;
        this.genreAnalyzer = genreAnalyzer;
        this.recommender = recommender;
        this.questionBank = questions;
        this.pathFinder = pathFinder;
    }

    //All the routes/pages/menu items on the website
    public void showAccount(Context ctx) {
        ctx.render("account", Map.of());
    }

    public void showQuiz(Context ctx) {
        ctx.render("quiz", Map.of("questions", questionBank.getQuestions()));
    }
    public void handleQuiz(Context ctx) {
        List<String> ticked = ctx.formParams("games");

        List<Integer> quizApps = new ArrayList<>();
        for (String value : ticked) {
            try {
                quizApps.add(Integer.parseInt(value));
            } catch (NumberFormatException e) {
                // skip anything that isn't a number (only happens if someone edits the form)
            }
        }

        if (quizApps.isEmpty()) {
            renderQuizWithError(ctx, "Tick at least one game so we can work out your taste.");
            return;
        }

        Map<Integer, Double> usrProfile =
                genreAnalyzer.calculateGenreTaste(quizApps, gameCatalog.getAllGameProfiles());

        if (usrProfile == null) {
            renderQuizWithError(ctx, "None of the games you ticked are in our catalog. Try ticking a few more.");
            return;
        }

        ctx.sessionAttribute("ownedAppIds", quizApps);
        ctx.sessionAttribute("usrProfile", usrProfile);
        ctx.redirect("/results");
    }
    private void renderQuizWithError(Context ctx, String error) {
        ctx.render("quiz", Map.of(
                "questions", questionBank.getQuestions(),
                "error", error));
    }

    public void showResults(Context ctx) {
        List<Integer> ownedAppIds = ctx.sessionAttribute("ownedAppIds");
        Map<Integer, Double> userProfile = ctx.sessionAttribute("usrProfile");
        if(ownedAppIds == null || userProfile== null) {
            ctx.render("results", Map.of(
                    "games", List.of(),
                    "message", "Could not load user preferences"
            ));
            return;
        }

        Map<Integer, Game> gameList = gameCatalog.getAllGames();
        var gProfiles = gameCatalog.getAllGameProfiles();

        //Load filters
        Map<String, String> filters = new HashMap<>();
        filters.put("Indie", ctx.queryParam("indie"));
        filters.put("Singleplayer", ctx.queryParam("singleplayer"));
        filters.put("Co-op", ctx.queryParam("coop"));

        //Make rank of games
        List<GameScore> gameScoreList = recommender.rankGames(userProfile, gProfiles, ownedAppIds, gameList, filters);

        //Which page to show: from ?page=N, 1 if missing or not a number
        int page = 1;
        String pageParam = ctx.queryParam("page");
        if (pageParam != null) {
            try {
                page = Integer.parseInt(pageParam);
            } catch (NumberFormatException e) {
                page = 1;
            }
        }

        //Number of pages, rounded up (at least 1), and keep the page inside that range
        int totalPages = Math.max(1, (gameScoreList.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(1, Math.min(page, totalPages));

        //Cut out this page's games
        int from = (page - 1) * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, gameScoreList.size());
        List<GameScore> pageGames = gameScoreList.subList(from, to);

        //Active filters, added to the page links so turning the page keeps them
        StringBuilder filterQuery = new StringBuilder();
        if (filters.get("Indie") != null) filterQuery.append("&indie=on");
        if (filters.get("Singleplayer") != null) filterQuery.append("&singleplayer=on");
        if (filters.get("Co-op") != null) filterQuery.append("&coop=on");

        //Data for the results page
        Map<String, Object> model = new HashMap<>();
        model.put("games", pageGames);
        model.put("page", page);
        model.put("totalPages", totalPages);
        model.put("startRank", from);
        model.put("filterQuery", filterQuery.toString());

        //Tell the page which filters are on, so the checkboxes stay ticked after reloading
        model.put("indie", filters.get("Indie") != null);
        model.put("singleplayer", filters.get("Singleplayer") != null);
        model.put("coop", filters.get("Co-op") != null);

        //No games left after filtering: explain instead of showing an empty page
        if (gameScoreList.isEmpty()) {
            model.put("message", "No games match these filters.");
        }

        ctx.render("results", model);
    }

    public void showPath(Context ctx) {
        // 1. the player's data from the session (written by Steam login or the quiz)
        List<Integer> ownedAppIds = ctx.sessionAttribute("ownedAppIds");
        Map<Integer, Double> usrProfile = ctx.sessionAttribute("usrProfile");
        if (ownedAppIds == null || usrProfile == null) {
            renderPathMessage(ctx, "Log in with Steam or take the quiz first.");
            return;
        }

        // 2. the game the player clicked: /path?appId=...
        int appId;
        try {
            appId = Integer.parseInt(ctx.queryParam("appId"));
        } catch (NumberFormatException e) {
            renderPathMessage(ctx, "No game chosen. Pick a game on the results page.");
            return;
        }

        // 3. catalog data; the clicked game must have a profile
        Map<Integer, GameProfile> gProfiles = gameCatalog.getAllGameProfiles();
        Map<Integer, Game> games = gameCatalog.getAllGames();
        GameProfile targetProfile = gProfiles.get(appId);
        Game targetGame = games.get(appId);
        if (targetProfile == null || targetGame == null) {
            renderPathMessage(ctx, "We can't build a path to this game.");
            return;
        }

        // 4. both ends of the path
        int start = pathFinder.topCluster(usrProfile);
        int target = pathFinder.topCluster(targetProfile.getClusters());

        // 5. the route through the clusters (only each cluster's strongest links)
        Map<Integer, Map<Integer, Double>> overlap = pathFinder.clusterOverlap(gProfiles);
        Map<Integer, Map<Integer, Double>> strongLinks = pathFinder.keepStrongest(overlap, PATH_NEIGHBORS);
        List<Integer> route = pathFinder.shortestRoute(strongLinks, start, target);
        if (route == null) {
            renderPathMessage(ctx, "No path found to " + targetGame.getName() + ".");
            return;
        }

        // 6. one bridge game per step
        List<Integer> bridges = pathFinder.pickBridgeGames(route, gProfiles, ownedAppIds, appId);

        // 7. turn ids into what the page shows
        List<PathStep> steps = new ArrayList<>();
        for (int i = 0; i < bridges.size(); i++) {
            String from = ClusterNames.nameOf(route.get(i));
            String to = ClusterNames.nameOf(route.get(i + 1));
            Integer bridgeId = bridges.get(i);

            if (bridgeId == null) {
                steps.add(new PathStep(from, null,
                        "No game you don't own mixes " + from + " and " + to + "."));
            } else {
                steps.add(new PathStep(from, games.get(bridgeId),
                        "Mixes " + from + " and " + to + "."));
            }
        }
        String targetCluster = ClusterNames.nameOf(target);
        steps.add(new PathStep(targetCluster, targetGame, "Your destination."));

        // 8. render
        Map<String, Object> model = new HashMap<>();
        model.put("steps", steps);
        model.put("targetName", targetGame.getName());
        if (route.size() == 1) {
            model.put("message", targetGame.getName() + " is already in your favorite area, "
                    + targetCluster + ". Play it directly!");
        }
        ctx.render("path", model);
    }

    private void renderPathMessage(Context ctx, String message) {
        ctx.render("path", Map.of("steps", List.of(), "message", message));
    }

    public void ShowSteamLogin(Context ctx) {
        ctx.render("steam", Map.of());
    }

    public void HandleSteamLogin(Context ctx) {
        String steamId = ctx.formParam("steamId");
        if (steamId == null || !steamId.matches("\\d{17}")) {
            ctx.render("steam", Map.of("error", "Enter a valid 17-digit SteamID64."));
            return;
        }
        try {
            var games = steamHandler.getOwnedGames(steamId);
            if (games.isEmpty()) {
                ctx.render("steam", Map.of("error",
                        "No games found. Make sure Game details is set to Public."));
                return;
            }
            var userProfile = genreAnalyzer.calculateGenreTaste(games, gameCatalog.getAllGameProfiles());
            if(userProfile == null) {
                ctx.render("steam", Map.of("error", "Could not load user recommendations, take the quiz?"));
                return;
            }
            ctx.sessionAttribute("steamId", steamId);
            ctx.sessionAttribute("ownedAppIds", games);
            ctx.sessionAttribute("usrProfile", userProfile);
            ctx.redirect("/results");
        } catch (IllegalStateException e) {
            e.printStackTrace();
            ctx.render("steam", Map.of("error", "Steam API key isn't configured on the server."));
        } catch (Exception e) {
            e.printStackTrace();
            ctx.render("steam", Map.of("error", "Couldn't reach Steam. Try again."));
        }
    }
}
