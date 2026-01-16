package com.example.deempledot.SupportActivity;


public class FaqModel {
    private String question;
    private String answer;
    // Helper for UI expansion
    private boolean expanded = false;

    public FaqModel() {} // Required for Firebase

    public FaqModel(String question, String answer) {
        this.question = question;
        this.answer = answer;
    }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public boolean isExpanded() { return expanded; }
    public void setExpanded(boolean expanded) { this.expanded = expanded; }
}