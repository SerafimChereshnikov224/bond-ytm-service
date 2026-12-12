package com.example.ytm;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            System.out.print(new YtmService().execute(args));
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println(YtmService.usage());
            System.exit(1);
        }
    }
}
