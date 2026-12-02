package com.larpannihilator.dataaccess;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class SteamHandler {
    private final String apiKey = Dotenv.load().get("STEAM_API_KEY", "");
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public List<String> getOwnedGames(String steamId) throws Exception {
        if (apiKey.isBlank()) throw new IllegalStateException("STEAM_API_KEY is missing");

        String url = "https://api.steampowered.com/IPlayerService/GetOwnedGames/v1/"
                + "?key=" + apiKey + "&steamid=" + steamId + "&include_appinfo=true";
        var request = HttpRequest.newBuilder(URI.create(url)).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());

        //400 - invalid steamid
        //200 - Correctly matched (off by one character as well)

        List<String> names = new ArrayList<>();
        JsonNode games = mapper.readTree(response.body()).path("response").path("games");
        for (JsonNode g : games) {
            names.add(g.path("name").asText());
        }
        return names;
    }
}