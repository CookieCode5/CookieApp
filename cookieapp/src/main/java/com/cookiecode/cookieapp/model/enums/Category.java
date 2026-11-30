package com.cookiecode.cookieapp.model.enums;

public enum Category {
    CAKE("Cake"),
    TART("Tarte"),
    COOKIE("Cookie"),
    BREAD("Pain"),
    PASTRY("Pâtisserie"),
    OTHER("Autre");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}