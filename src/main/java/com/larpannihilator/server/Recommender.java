package com.larpannihilator.server;

import com.larpannihilator.model.Game;
import com.larpannihilator.model.GameProfile;
import com.larpannihilator.model.GameScore;

import java.util.*;

public class Recommender {

    public List<GameScore> rankGames(Map<Integer, Double> usrProfile, Map<Integer, GameProfile> gProfiles, List<Integer> ownedApps, Map<Integer, Game> gList) {
        //cheap lookup
        Set<Integer> ownedGames = new HashSet<>(ownedApps);

        //getting player's length
        double usrLngth = 0.0;
        for(var clusterShare : usrProfile.entrySet()){
            usrLngth += clusterShare.getValue() * clusterShare.getValue();
        }
        usrLngth = Math.sqrt(usrLngth);

        List<GameScore> rankedGames = new ArrayList<>();
        for(var g : gList.entrySet()){
            //dont show games in usr's steam + no profile
            if(ownedGames.contains(g.getValue().getAppId())) continue;
            if(gProfiles.get(g.getKey()) == null) continue;

            //skip recommending sexual content/hentai/nsfw
            Set<String> tags = new HashSet<>(g.getValue().getTags());
            if(tags.contains("Sexual Content") || tags.contains("Hentai") || tags.contains("NSFW")) continue;

            //retrieve game's profile
            GameProfile gProfile = gProfiles.get(g.getKey());
            Map<Integer, Double> gClusters = gProfile.getClusters();

            //get dot product + game length(sum of game clusters x usr's "affinity" for that cluster)
            double dotProd = 0.0;
            double gLngth = 0.0;
            for(var cluster : gClusters.entrySet()){
                dotProd += cluster.getValue() * usrProfile.getOrDefault(cluster.getKey(), 0.0);
                gLngth += cluster.getValue() * cluster.getValue();
            }
            gLngth = Math.sqrt(gLngth);

            //get cosine similarity
            double similarity = dotProd / (usrLngth * gLngth);
            var matchPercent = Math.round(similarity * 100);
            rankedGames.add(new GameScore(g.getValue(), (int) matchPercent));
        }
        rankedGames.sort(Comparator.comparingInt(GameScore::getMatchPercent));
        return rankedGames;
    }
}
