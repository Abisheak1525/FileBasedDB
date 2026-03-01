package com.database.engine.util;

import java.io.IOException;

import com.database.engine.model.Database;

public class DatabaseHolder{
    private static final Database DB ;

    static {
        try {
            DB = new Database("C:\\Users\\abish\\Downloads\\DataBase\\DataBase\\MyDatabase");
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    public static Database getDB() {
        return DB;
    }
}
