package com.larpannihilator.model;

public class Game {
    private final int appID;
    private final String name;
    private final String type;

    public Game(int appID, String name, String type) {
        this.appID = appID;
        this.name = name;
        this.type = type;
    }

    //getters
    public int getAppId() {
        return appID;
    }
    public String getName() {
        return name;
    }
    public String getType() {
        return type;
    }


}
