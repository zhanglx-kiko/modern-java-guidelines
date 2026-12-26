package com.example.cli;

public final class Main {
    public static void main(String[] args) {
        System.exit(run(args));
    }

    public static int run(String[] args) {
        return args.length == 0 ? 2 : 0;
    }
}
