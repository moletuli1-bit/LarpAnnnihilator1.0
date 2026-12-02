package com.larpannihilator.server;

import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.model.Game;
import com.larpannihilator.model.GameScore;
import io.javalin.http.Context;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ServiceDispatcher {
    //Goal/Job: receive every request made by the browser/localhost and handle them in here.
    //          Communicate back to browser

    private final IGameCatalog gameCatalog;

    public ServiceDispatcher(IGameCatalog gameCatalog) {
        this.gameCatalog = gameCatalog;
    }

    //All the routes/pages/menu items on the website
    public void showAccount(Context ctx) {
        ctx.render("account", Map.of());
    }
    public void showQuiz(Context ctx) {
        ctx.render("quiz", Map.of());
    }
    public void showResults(Context ctx) {
        List<Game> gameList = gameCatalog.getAllGames();

        List<GameScore> gameScoreList = new ArrayList<>();
        for (Game g : gameList) {
            //TODO: add Recommender scores in GameScore construct
            gameScoreList.add(new GameScore(g, List.of(), 0));
        }

        ctx.render("results", Map.of("games", gameScoreList));
    }
    public void showPath(Context ctx) {
        ctx.render("path", Map.of());
    }
}
