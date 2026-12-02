package com.larpannihilator.server;
import com.larpannihilator.dataaccess.SteamHandler;
import io.javalin.http.Context;

import java.util.Map;

public class ServiceDispatcher {
    //Goal/Job: receive every request made by the browser/localhost and handle them in here.
    //          Communicate back to browser
    private final SteamHandler steamHandler = new SteamHandler();
    //All the routes/pages/menu items on the website
    public void ShowAccount(Context ctx) {
        ctx.render("account", Map.of());
    }

    public void ShowQuiz(Context ctx) {
        ctx.render("quiz", Map.of());
    }

    public void ShowResults(Context ctx) {
        ctx.render("results", Map.of());
    }

    public void ShowPath(Context ctx) {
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
            ctx.sessionAttribute("steamId", steamId);
            // later: save to the database / pass to the recommendation logic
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
