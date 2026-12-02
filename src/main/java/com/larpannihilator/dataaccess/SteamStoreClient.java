package com.larpannihilator.dataaccess;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class SteamStoreClient {
    private final HttpClient client;

    public SteamStoreClient() {
        this.client = HttpClient.newHttpClient();
    }

    public String fetchAppDetails(int appId) throws IOException, InterruptedException {
        String steamUrl = "https://store.steampowered.com/api/appdetails?appids=" + appId + "&l=english";
        HttpRequest steamRequest = HttpRequest.newBuilder(URI.create(steamUrl)).GET().build();
        HttpResponse<String> steamResponse = client.send(steamRequest, HttpResponse.BodyHandlers.ofString());

        if(steamResponse.statusCode() != 200){
            throw new IOException("Steam store returned status code " + steamResponse.statusCode() + " for app " + appId);
        }
        return steamResponse.body();
    }
}
