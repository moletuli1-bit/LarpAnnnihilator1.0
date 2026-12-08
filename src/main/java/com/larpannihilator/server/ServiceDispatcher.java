package com.larpannihilator.server;

import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.contracts.IQuestionBank;
import com.larpannihilator.dataaccess.SteamHandler;
import com.larpannihilator.model.Game;
import com.larpannihilator.model.GameProfile;
import com.larpannihilator.model.GameScore;
import io.javalin.http.Context;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServiceDispatcher {
    //Goal/Job: receive every request made by the browser/localhost and handle them in here.
    //          Communicate back to browser

    private final IGameCatalog gameCatalog;
    private final SteamHandler steamHandler;
    private final GenreAnalyzer genreAnalyzer;
    private final Recommender recommender;
    private final IQuestionBank questionBank;

    private static final int PAGE_SIZE = 20;

    public ServiceDispatcher(IGameCatalog gameCatalog, SteamHandler steamHandler, GenreAnalyzer genreAnalyzer,
                             Recommender recommender, IQuestionBank questions) {
        this.gameCatalog = gameCatalog;
        this.steamHandler = steamHandler;
        this.genreAnalyzer = genreAnalyzer;
        this.recommender = recommender;
        this.questionBank = questions;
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
        ctx.render("path", Map.of());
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
