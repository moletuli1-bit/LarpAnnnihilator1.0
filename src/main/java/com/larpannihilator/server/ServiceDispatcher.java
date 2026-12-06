package com.larpannihilator.server;

import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.dataaccess.SteamHandler;
import com.larpannihilator.model.Game;
import com.larpannihilator.model.GameProfile;
import com.larpannihilator.model.GameScore;
import io.javalin.http.Context;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ServiceDispatcher {
    //Goal/Job: receive every request made by the browser/localhost and handle them in here.
    //          Communicate back to browser

    private final IGameCatalog gameCatalog;
    private final SteamHandler steamHandler;
    private final GenreAnalyzer genreAnalyzer;
    private final Recommender recommender;

    public ServiceDispatcher(IGameCatalog gameCatalog, SteamHandler steamHandler, GenreAnalyzer genreAnalyzer, Recommender recommender) {
        this.gameCatalog = gameCatalog;
        this.steamHandler = steamHandler;
        this.genreAnalyzer = genreAnalyzer;
        this.recommender = recommender;
    }

    //All the routes/pages/menu items on the website
    public void showAccount(Context ctx) {
        ctx.render("account", Map.of());
    }
    public void showQuiz(Context ctx) {
        ctx.render("quiz", Map.of());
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

        //Make rank of games
        List<GameScore> gameScoreList = recommender.rankGames(userProfile, gProfiles, ownedAppIds, gameList);

        ctx.render("results", Map.of("games", gameScoreList));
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
