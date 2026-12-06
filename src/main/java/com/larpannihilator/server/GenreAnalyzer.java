package com.larpannihilator.server;

import com.larpannihilator.model.GameProfile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GenreAnalyzer {

    public Map<Integer, Double> calculateGenreTaste(List<Integer> ownedApps, Map<Integer, GameProfile> gProfiles) {
        Map<Integer, Double> userProfile = new HashMap<>();
        double totalWeight = 0.0;
        //comb through user's owned games
        for(int appId : ownedApps){
            GameProfile gameProfile;
            //get that owned game's profile (cluster shares)
            gameProfile = gProfiles.get(appId);
            if(gameProfile == null){
                continue;   //just in case the user's owned game isn't in our catalog
            }
            for(var cluster : gameProfile.getClusters().entrySet()){
                //go into userProfile and search for the same cluster in our current game profile and compute user's total share of that cluster
                userProfile.merge(cluster.getKey(), cluster.getValue(), Double::sum);
                totalWeight += cluster.getValue();
            }
        }
        if(userProfile.isEmpty()) return null;      //
        for(var cluster : userProfile.entrySet()){
            cluster.setValue(cluster.getValue() / totalWeight);
        }
        return userProfile;
    }
}
