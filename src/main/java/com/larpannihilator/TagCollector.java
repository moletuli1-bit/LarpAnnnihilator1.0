package com.larpannihilator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.larpannihilator.dataaccess.SteamSpyClient;
import com.larpannihilator.dataaccess.SteamStoreClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class TagCollector {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        SteamSpyClient steamSpyClient = new SteamSpyClient();
        SteamStoreClient steamStoreClient = new SteamStoreClient();

        //Where to save retrieved data : file
        Path storeFolder = Path.of("data", "raw", "store");
        Files.createDirectories(storeFolder);
        Path spyFolder = Path.of("data", "raw", "spy");
        Files.createDirectories(spyFolder);

        List<Integer> failedIds = new ArrayList<>();

        ObjectMapper mapper = new ObjectMapper();

        int ids[] = {730, 413150, 367520, 504230, 698780, 1346460, 3732660, 1171980, 431960, 378648, 1092840, 219, 247750};

        for(int id : ids) {
            try {
                //Where to store the steam store resposnes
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
    }
}
