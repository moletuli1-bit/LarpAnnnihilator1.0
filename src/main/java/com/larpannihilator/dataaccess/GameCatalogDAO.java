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
    public Map<Integer, Game> getAllGames() {
        Map<Integer, Game> gameList = new HashMap<>();

        //build tags first: app id -> that game's tag names, highest-voted first
        Map<Integer, List<String>> gTags = new HashMap<>();
        String tagSql = "SELECT gt.app_id, t.name " +
                "FROM game_tags gt " +
                "JOIN tags t ON t.tag_id = gt.tag_id " +
                "ORDER BY gt.app_id, gt.rank";
        try (Connection conn = laDB.connect();
             PreparedStatement tagStmt = conn.prepareStatement(tagSql);
             ResultSet rs = tagStmt.executeQuery()) {
            while (rs.next()) {
                var appId = rs.getInt("app_id");
                var tagName = rs.getString("name");

                gTags.computeIfAbsent(appId, k -> new ArrayList<>()).add(tagName);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read tags from database...", e);
        }

        String gameQuery = "SELECT app_id, name, type FROM games";
        try (Connection conn = laDB.connect();
             PreparedStatement select = conn.prepareStatement(gameQuery);
             ResultSet rs = select.executeQuery()) {
            while (rs.next()) {
                var id = rs.getInt("app_id");
                Game g =  new Game(id, rs.getString("name"), rs.getString("type"), gTags.getOrDefault(id, List.of()));
                gameList.put(id, g);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read games from database...", e);
        }
        return gameList;
    }

    @Override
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

    @Override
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

    @Override
    public Map<Integer, GameProfile> getAllTagProfiles() {
        // only tags that take part in clustering: same exclusions and minimum game count as the script
        String sql = "SELECT app_id, tag_id, votes FROM game_tags "
                + "WHERE tag_id IN (SELECT tag_id FROM cluster_tags)";

        Map<Integer, Map<Integer, Double>> votesByGame = new HashMap<>();

        try (Connection conn = laDB.connect();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int appId = rs.getInt("app_id");
                int tagId = rs.getInt("tag_id");
                double votes = rs.getInt("votes");
                votesByGame.computeIfAbsent(appId, k -> new HashMap<>()).put(tagId, votes);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load tag profiles", e);
        }

        // turn raw votes into shares that add up to 1 per game
        Map<Integer, GameProfile> profiles = new HashMap<>();
        for (var entry : votesByGame.entrySet()) {
            Map<Integer, Double> tagVotes = entry.getValue();

            double total = 0.0;
            for (double votes : tagVotes.values()) {
                total += votes;
            }
            if (total <= 0) {
                continue;
            }

            Map<Integer, Double> shares = new HashMap<>();
            for (var tag : tagVotes.entrySet()) {
                shares.put(tag.getKey(), tag.getValue() / total);
            }
            profiles.put(entry.getKey(), new GameProfile(entry.getKey(), shares));
        }
        return profiles;
    }
}
