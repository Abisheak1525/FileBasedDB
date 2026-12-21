package com.database.engine.util;

import java.io.IOException;

import com.database.engine.model.Database;

public class DatabaseHolder{
    private static final Database DB ;

    static {
        String dir = DatabaseConfig.resolveDirectory();
        try {
            DB = new Database(dir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize database at " + dir, e);
        }
    }

    public static Database getDB() {
        return DB;
    }
}
