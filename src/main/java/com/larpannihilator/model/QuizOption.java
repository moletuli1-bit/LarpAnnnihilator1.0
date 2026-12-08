package com.larpannihilator.model;

public class QuizOption {
    private final int appId;
    private final String name;

    public QuizOption(int appId, String name){
        this.appId = appId;
        this.name = name;
    }

    //getters
    public int getValue(){
        return this.appId;
    }
    public String getLabel(){
        return this.name;
    }
}
