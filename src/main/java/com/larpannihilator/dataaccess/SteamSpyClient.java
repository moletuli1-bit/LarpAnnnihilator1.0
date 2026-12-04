package com.larpannihilator.dataaccess;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class SteamSpyClient {
    private final HttpClient client;

    public SteamSpyClient() {
        this.client = HttpClient.newHttpClient();
    }

    public String fetchAppDetails(int appId) throws IOException, InterruptedException {
        String steamSpyUrl = "https://steamspy.com/api.php?request=appdetails&appid=" + appId;
        HttpRequest steamSpyRequest = HttpRequest.newBuilder(URI.create(steamSpyUrl)).GET().build();
        HttpResponse<String> steamSpyResponse = client.send(steamSpyRequest, HttpResponse.BodyHandlers.ofString());

        if(steamSpyResponse.statusCode() != 200){
            throw new IOException("SteamSpy returned status code " + steamSpyResponse.statusCode() + " for app " + appId);
        }
        return steamSpyResponse.body();
    }

    public String fetchAllPage(int page) throws IOException, InterruptedException {
        String steamSpyUrl = "https://steamspy.com/api.php?request=all&page=" + page;
        HttpRequest steamSpyRequest = HttpRequest.newBuilder(URI.create(steamSpyUrl)).GET().build();
        HttpResponse<String> steamSpyResponse = client.send(steamSpyRequest, HttpResponse.BodyHandlers.ofString());

        if(steamSpyResponse.statusCode() != 200){
            throw new IOException("SteamSpy returned status code " + steamSpyResponse.statusCode() + " for page " + page);
        }
        return steamSpyResponse.body();
    }
}
