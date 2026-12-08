package com.larpannihilator.model;

import java.util.List;

public class Question {
    private final int id;
    private final String text;
    private final List<QuizOption> options;

    public Question(int id, String text, List<QuizOption> options) {
        this.id = id;
        this.text = text;
        this.options = options;
    }

    //getters
    public int getId(){
        return this.id;
    }
    public String getText(){
        return this.text;
    }
    public List<QuizOption> getOptions(){
        return this.options;
    }
}
