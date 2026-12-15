package com.library.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Picks the storage at startup. If db.properties exists and the database
 * can be reached, MySQL is used; otherwise the app falls back to CSV files.
 */
public final class StorageFactory {

    private static final Path CONFIG = Paths.get("db.properties");

    private StorageFactory() { }

    public static Storage create() {
        if (!Files.exists(CONFIG)) {
            return new FileStorage("data");
        }

        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG)) {
            p.load(in);
        } catch (IOException e) {
            System.out.println("Could not read db.properties: " + e.getMessage());
            return new FileStorage("data");
        }

        DatabaseStorage db = new DatabaseStorage(
                p.getProperty("db.url", "").trim(),
                p.getProperty("db.user", "").trim(),
                p.getProperty("db.password", ""));
        try {
            db.init();
            return db;
        } catch (IOException e) {
            System.out.println("Could not connect to the database: " + e.getMessage());
            if (e.getMessage() != null && e.getMessage().contains("No suitable driver")) {
                System.out.println("Put the MySQL Connector/J jar in the lib folder (see README).");
            }
            System.out.println("Using CSV files instead.");
            return new FileStorage("data");
        }
    }
}
