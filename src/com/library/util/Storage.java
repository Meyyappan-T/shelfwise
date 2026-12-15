package com.library.util;

import com.library.service.LibraryService;

import java.io.IOException;

/**
 * Where the library is kept between runs. FileStorage writes CSV files,
 * DatabaseStorage uses MySQL. The rest of the app only sees this interface.
 */
public interface Storage {

    /** Writes the whole library out. */
    void save(LibraryService library) throws IOException;

    /** Reads saved data into the library. Returns false if there was nothing saved yet. */
    boolean load(LibraryService library) throws IOException;

    /** Short name shown at startup, e.g. "CSV files in data/". */
    String describe();
}
