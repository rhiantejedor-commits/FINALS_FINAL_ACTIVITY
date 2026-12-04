package com.example.finals_final_activity;

public class DataInput {
    public String id;
    public String title;
    public String description;

    public DataInput() {}

    public DataInput(String id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    @Override
    public String toString() {
        return title + "\n" + description;
    }
}