package com.larpannihilator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class TagCollector {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        ObjectMapper mapper = new ObjectMapper();

        int ids[] = {730, 413150, 367520, 504230, 698780, 1346460, 3732660, 1171980, 431960, 378648, 1092840, 219, 247750};

        for(int id : ids) {
            //building steamspy url request for data and sending it. Then receiving the response
            String steamspy_url = "https://steamspy.com/api.php?request=appdetails&appid=" + id;
            HttpRequest steamspy_request = HttpRequest.newBuilder(URI.create(steamspy_url)).GET().build();
            HttpResponse<String> steamspy_response = client.send(steamspy_request, HttpResponse.BodyHandlers.ofString());

            //same as steamspy but with steam api
            String steam_url = "https://store.steampowered.com/api/appdetails?appids=" + id + "&1=english";
            HttpRequest steam_request = HttpRequest.newBuilder(URI.create(steam_url)).GET().build();
            HttpResponse<String> steam_response = client.send(steam_request, HttpResponse.BodyHandlers.ofString());

            //steamspy : tags
            JsonNode ss_game = mapper.readTree(steamspy_response.body());

            //steam : name + type
            JsonNode s_game =  mapper.readTree(steam_response.body()).path(String.valueOf(id)).path("data");

            System.out.println(s_game.get("name").asText());
            System.out.println(s_game.get("type").asText());
            System.out.println(ss_game.get("tags"));
            System.out.println(s_game.get("genres"));

            Thread.sleep(1000);
        }

        //building steamspy url request for data and sending it. Then receiving the response
        String steamspy_url = "https://steamspy.com/api.php?request=all&page=0";
        HttpRequest steamspy_request = HttpRequest.newBuilder(URI.create(steamspy_url)).GET().build();
        HttpResponse<String> steamspy_response = client.send(steamspy_request, HttpResponse.BodyHandlers.ofString());

        System.out.println(steamspy_response.body());
    }
}
