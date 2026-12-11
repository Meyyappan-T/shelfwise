package com.library.model;

/** Demonstrates: enums with fields and a lookup method. */
public enum Genre {
    FICTION("Fiction"),
    SCIENCE("Science"),
    TECHNOLOGY("Technology"),
    HISTORY("History"),
    OTHER("Other");

    private final String label;

    Genre(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Case-insensitive lookup that falls back to OTHER instead of throwing. */
    public static Genre from(String text) {
        for (Genre g : values()) {
            if (g.name().equalsIgnoreCase(text) || g.label.equalsIgnoreCase(text)) return g;
        }
        return OTHER;
    }
}
