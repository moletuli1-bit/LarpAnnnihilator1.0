package com.larpannihilator.model;

import java.util.Map;

public class GameProfile {
    private final int appId;
    private final Map<Integer, Double> clusters;

    public GameProfile(int appId, Map<Integer, Double> clusters){
        this.appId = appId;
        this.clusters = clusters;
    }

    //getters
    public int getAppId() {
        return appId;
    }
    public double getClusterShare(int c){
        return clusters.getOrDefault(c, 0.0);
    }
    public Map<Integer, Double> getClusters() {
        return this.clusters;
    }
}
