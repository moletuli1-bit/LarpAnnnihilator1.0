package com.larpannihilator.contracts;

import com.larpannihilator.model.Game;
import java.util.List;
import java.util.Map;

public interface IGameCatalog {
    List<Game> getAllGames();
    public void saveGame(int appId, String name, String type, Map<String, Integer> tags);
}
