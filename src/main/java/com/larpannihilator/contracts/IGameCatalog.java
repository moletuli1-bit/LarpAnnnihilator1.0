package com.larpannihilator.contracts;

import com.larpannihilator.model.Game;
import com.larpannihilator.model.GameProfile;

import java.util.List;
import java.util.Map;

public interface IGameCatalog {
    Map<Integer, Game> getAllGames();
    public void saveGame(int appId, String name, String type, Map<String, Integer> tags);
    public Map<Integer, GameProfile> getAllGameProfiles();
    Map<Integer, GameProfile> getAllTagProfiles();
}
