package com.larpannihilator.dataaccess;

import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.model.Game;
import com.larpannihilator.model.GameProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    public void saveGame(int appId, String name, String type, Map<String, Integer> tags) {
        String gameSql      = "INSERT OR REPLACE INTO games (app_id, name, type) VALUES (?, ?, ?)";
        String clearTagsSql = "DELETE FROM game_tags WHERE app_id = ?";
        String tagSql       = "INSERT OR IGNORE INTO tags (name) VALUES (?)";
        String tagIdSql     = "SELECT tag_id FROM tags WHERE name = ?";
        String gameTagSql   = "INSERT INTO game_tags (app_id, tag_id, votes, rank) VALUES (?, ?, ?, ?)";

        try (Connection conn = laDB.connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement gameStmt      = conn.prepareStatement(gameSql);
                 PreparedStatement clearTagsStmt = conn.prepareStatement(clearTagsSql);
                 PreparedStatement tagStmt       = conn.prepareStatement(tagSql);
                 PreparedStatement tagIdStmt     = conn.prepareStatement(tagIdSql);
                 PreparedStatement gameTagStmt   = conn.prepareStatement(gameTagSql)) {

                // 1. the game itself
                gameStmt.setInt(1, appId);
                gameStmt.setString(2, name);
                gameStmt.setString(3, type);
                gameStmt.executeUpdate();

                // 2. remove this game's old tag links (if any) before adding the current ones
                clearTagsStmt.setInt(1, appId);
                clearTagsStmt.executeUpdate();

                // 3. each tag, in vote order
                int rank = 1;
                for (Map.Entry<String, Integer> tag : tags.entrySet()) {
                    String tagName = tag.getKey();
                    int votes = tag.getValue();

                    tagStmt.setString(1, tagName);
                    tagStmt.executeUpdate();

                    tagIdStmt.setString(1, tagName);
                    int tagId;
                    try (ResultSet rs = tagIdStmt.executeQuery()) {
                        rs.next();
                        tagId = rs.getInt("tag_id");
                    }

                    gameTagStmt.setInt(1, appId);
                    gameTagStmt.setInt(2, tagId);
                    gameTagStmt.setInt(3, votes);
                    gameTagStmt.setInt(4, rank);
                    gameTagStmt.executeUpdate();

                    rank++;
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not save game " + appId, e);
        }
    }

    public Map<Integer, GameProfile> getAllGameProfiles(){
        String clusterSql = "SELECT app_id, cluster_id, score FROM game_clusters";
        Map<Integer, GameProfile> gameProfiles = new HashMap<>();
        Map<Integer, Map<Integer, Double>> gameClusterScores = new HashMap<>();
        try (Connection conn = laDB.connect();
             PreparedStatement clusterStmt = conn.prepareStatement(clusterSql);
             ResultSet rs = clusterStmt.executeQuery();) {
                while(rs.next()){
                    var appId = rs.getInt("app_id");
                    var clusterId = rs.getInt("cluster_id");
                    var score = rs.getDouble("score");

                    gameClusterScores.computeIfAbsent(appId, k -> new HashMap<>()).put(clusterId, score);
                }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read cluster from database...", e);
        }
        for(var entry : gameClusterScores.entrySet()){
            gameProfiles.put(entry.getKey(), new GameProfile(entry.getKey(), entry.getValue()));
        }
        return gameProfiles;
    }
}
