package com.larpannihilator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.dataaccess.Database;
import com.larpannihilator.dataaccess.GameCatalogDAO;
import com.larpannihilator.dataaccess.SteamSpyClient;
import com.larpannihilator.dataaccess.SteamStoreClient;
import io.github.cdimascio.dotenv.Dotenv;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class TagCollector {
    public static void main(String[] args) throws Exception {
        SteamSpyClient steamSpyClient = new SteamSpyClient();
        SteamStoreClient steamStoreClient = new SteamStoreClient();

        //loading the environment variables
        Dotenv dotenv = Dotenv.load();
        //Initialize db
        Database db = new Database(dotenv.get("DB_PATH", "data/la.db"));
        db.initialize();
        //gamecatalog variable to save games into database
        IGameCatalog gCatalog = new GameCatalogDAO(db);

        //Where to save retrieved data : file
        Path storeFolder = Path.of("data", "raw", "store");
        Files.createDirectories(storeFolder);
        Path spyFolder = Path.of("data", "raw", "spy");
        Files.createDirectories(spyFolder);

        List<Integer> failedIds = new ArrayList<>();

        int ids[] = {730, 413150, 367520, 504230, 698780, 1346460, 3732660, 1171980, 431960, 378648, 1092840, 219, 247750};

        //fetching games and saving them within a json file in data/raw/(store/spy)
        for(int id : ids) {
            try {
                //Where to store the steam store responses
                Path storeFile = storeFolder.resolve(id + ".json");
                if(!Files.exists(storeFile)) {
                    String storeJson = steamStoreClient.fetchAppDetails(id);
                    Files.writeString(storeFile, storeJson);
                    Thread.sleep(1500);
                }

                //Where to store the steam spy responses
                Path spyFile = spyFolder.resolve(id + ".json");
                if(!Files.exists(spyFile)) {
                    String spyJson = steamSpyClient.fetchAppDetails(id);
                    Files.writeString(spyFile, spyJson);
                    Thread.sleep(1000);
                }
            } catch (Exception e) {
                System.out.println(id + e.getMessage());
                failedIds.add(id);
            }
        }

        var mapper = new ObjectMapper();

        //Checks of fecthed games from steam to filter out failed saves/corrupted saves/software saved as 'game'
        for(int id : ids) {
            if(!Files.exists(spyFolder.resolve(id + ".json")) || !Files.exists(storeFolder.resolve(id + ".json"))) {
                System.out.println(id + " was not saved as a json file correctly...");
                continue;
            }
            try{
                //path to open the saved json file of the game (store+spy)
                String spyString = Files.readString(spyFolder.resolve(id + ".json"));
                String storeString = Files.readString(storeFolder.resolve(id + ".json"));

                System.out.println(id);
                System.out.println(spyString);
                System.out.println(storeString);

                //genre ids related to Software
                Set<String> softwareIds = Set.of("51", "53", "55", "57");
                //GameCatalog variable to save game into 'games' + 'tags'+ 'game_tags'


                JsonNode storeReader = mapper.readTree(storeString).path(String.valueOf(id));
                JsonNode spyReader = mapper.readTree(spyString);

                //Checking if the fetched game is valid to store within database
                if(!isAppIdValid(id, spyReader, storeReader, softwareIds)){
                    continue;
                }

                //Make hashmap for the tags in our new game we found
                LinkedHashMap<String, Integer> tagsVotes = new LinkedHashMap<>();
                JsonNode tags = spyReader.path("tags");
                for(var tag : tags.properties()){
                    tagsVotes.put(tag.getKey().trim(), tag.getValue().asInt());
                }
                gCatalog.saveGame(id,
                                  storeReader.path("data").path("name").asText(),
                                  storeReader.path("data").path("type").asText(),
                                  tagsVotes);
            } catch(Exception e){

            }

            //given delays, do you know how to calculate cycle time?
            //what's cycle time, latency of instruction?
        }
    }

    public static boolean isAppIdValid(int id, JsonNode spyReader, JsonNode storeReader, Set<String> softwareIds) {
        //Check if game was properly fetched and saved from steam store into its store.json file
        if(!storeReader.path("success").asBoolean()){
            System.out.println(id + ": Correctly found file, no data available in store...");
            return false;
        }
        //Check if store.json has the correct 'type'
        if(!storeReader.path("data").path("type").asText().equals("game")){
            System.out.println(id + " is not a game...");
            return false;
        }
        //Even wallpaper engine has a 'game' type but isn't, so we have to look at genre as well
        boolean isSoftware = false;
        JsonNode genres = storeReader.path("data").path("genres");
        for(JsonNode genre : genres){
            String genreId = genre.path("id").asText();
            if(softwareIds.contains(genreId)){
                //this 'game' is not an actual game
                isSoftware = true;
                break;
            }
        }
        if(isSoftware){
            System.out.println(id + ": Software found...");
            return false;
        }

        //Check if our valid game have valid tags in steamspy
        JsonNode tags = spyReader.path("tags");
        if(!tags.isObject() || tags.isEmpty()){
            System.out.println(id + " tags is missing or is not an object...");
            return false;
        }
        return true;
    }
}
