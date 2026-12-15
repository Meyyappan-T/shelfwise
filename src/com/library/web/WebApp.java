package com.library.web;

import com.library.service.LibraryService;
import com.library.util.Storage;
import com.library.util.StorageFactory;
import com.library.util.SampleData;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Starts Shelfwise in the browser using the HTTP server that ships with the JDK.
 *
 *   java -cp out com.library.web.WebApp          (port 8080)
 *   java -cp out com.library.web.WebApp 9090     (another port)
 */
public class WebApp {

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;

        LibraryService library = new LibraryService();
        Storage storage = StorageFactory.create();
        if (!storage.load(library)) {
            SampleData.fill(library);
            storage.save(library);
        }

        Path webRoot = Paths.get("web");
        if (!Files.isDirectory(webRoot)) {
            System.out.println("Can't find the 'web' folder. Run this from the project folder.");
            return;
        }

        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", port), 0);
        server.createContext("/api", new ApiHandler(library, storage));
        server.createContext("/", new StaticHandler(webRoot));
        server.start();

        System.out.println("Data is stored in: " + storage.describe());
        System.out.println("Shelfwise is running at http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop.");
    }
}
