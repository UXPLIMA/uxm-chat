package com.uxplima.chat.domain.filter;

public final class Similarity {

    private Similarity() {}

    public static double of(String first, String second) {
        if (first.equals(second)) {
            return 1;
        }
        int longest = Math.max(first.length(), second.length());
        if (longest == 0) {
            return 1;
        }
        return 1 - (double) distance(first, second) / longest;
    }

    public static int distance(String first, String second) {
        int[] previous = new int[second.length() + 1];
        int[] current = new int[second.length() + 1];
        for (int j = 0; j <= second.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= first.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= second.length(); j++) {
                int cost = first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[second.length()];
    }
}
