package com.larpannihilator.dataaccess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;

public class Database {
    private final String dbPath;

    public Database(String dbPath) {
        this.dbPath = dbPath;
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + dbPath);
    }

    //open up database and create if not created
    public void initialize() throws SQLException, IOException {
        Path folder = Path.of(this.dbPath).getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        try (Connection conn = connect();
             Statement statement = conn.createStatement()) {
            //games table
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS games (
                        app_id INTEGER PRIMARY KEY,
                        name   TEXT NOT NULL,
                        type   TEXT NOT NULL DEFAULT 'game'
                    )
                    """);

            //tags table
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tags (
                        tag_id    INTEGER PRIMARY KEY,
                        name      TEXT NOT NULL UNIQUE,
                        category  TEXT,
                        role      TEXT
                    )
                    """);

            //game-tag relationship table
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS game_tags (
                        app_id INTEGER NOT NULL REFERENCES games(app_id),
                        tag_id INTEGER NOT NULL REFERENCES tags(tag_id),
                        votes  INTEGER NOT NULL,
                        rank   INTEGER NOT NULL,
                        PRIMARY KEY (app_id, tag_id)
                    )
                    """);
        }
        //seedGames();
    }

    //seeding database with mock games
    private void seedGames() throws SQLException{
        String sql = "INSERT OR IGNORE INTO games (app_id, name, type) VALUES (?, ?, ?)";
        try (Connection conn = connect();
             PreparedStatement insert = conn.prepareStatement(sql)) {
            addGame(insert, 413150, "Stardew Valley");
            addGame(insert, 620, "Portal 2");
            addGame(insert, 1145360, "Hades");
            addGame(insert, 367520, "Hollow Knight");
            addGame(insert, 292030, "The Witcher 3: Wild Hunt");
            addGame(insert, 427520, "Factorio");
            addGame(insert, 289070, "Sid Meier's Civilization VI");
            addGame(insert, 753640, "Outer Wilds");
            addGame(insert, 504230, "Celeste");
            addGame(insert, 227300, "Euro Truck Simulator 2");
            addGame(insert, 698780, "Doki Doki Literature Club!");
        }
    }
    private void addGame(PreparedStatement insert, int appId, String name) throws SQLException {
        insert.setInt(1, appId);
        insert.setString(2, name);
        insert.setString(3, "game");
        insert.executeUpdate();
    }
}
