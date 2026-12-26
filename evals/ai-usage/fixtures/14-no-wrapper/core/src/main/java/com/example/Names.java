package com.example;

public final class Names {
    private Names() {}

    public static String defaultName() {
        String name = "guest";
        System.out.println("Using default name");
        return name;
    }
}
