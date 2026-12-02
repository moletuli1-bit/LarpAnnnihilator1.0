package com.larpannihilator.dataaccess;

import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.model.Game;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class GameCatalogDAO implements IGameCatalog {
    private final Database laDB;

    public GameCatalogDAO(Database laDB) {
        this.laDB = laDB;
    }

    @Override
    public List<Game> getAllGames() {
        List<Game> gameList = new ArrayList<>();
        String query = "SELECT app_id, name, type FROM games";
        try (Connection conn = laDB.connect();
             PreparedStatement select = conn.prepareStatement(query);
             ResultSet rs = select.executeQuery()) {
            while (rs.next()) {
                Game g =  new Game(rs.getInt("app_id"), rs.getString("name"), rs.getString("type"));
                gameList.add(g);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read games from database...", e);
        }
        return gameList;
    }
}
