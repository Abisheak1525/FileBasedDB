package com.database.engine.util;

import java.io.File;

/**
 * Single source of truth for where the database directory lives, shared by
 * the console app and every servlet so they can never point at different data.
 *
 * Resolution order:
 *   1. JVM system property  -Dfiledb.dir=...
 *   2. Environment variable FILEDB_DIR
 *   3. Default: {user.home}/Downloads/DataBase/DataBase/MyDatabase
 *      (the directory the web app has been using so far)
 */
public final class DatabaseConfig {

    public static final String SYSTEM_PROPERTY = "filedb.dir";
    public static final String ENV_VARIABLE = "FILEDB_DIR";

    private DatabaseConfig() {
    }

    public static String resolveDirectory() {
        return resolveDirectory(System.getProperty(SYSTEM_PROPERTY), System.getenv(ENV_VARIABLE),
                System.getProperty("user.home"));
    }

    static String resolveDirectory(String systemProperty, String envVariable, String userHome) {
        if (systemProperty != null && !systemProperty.isBlank()) {
            return systemProperty.trim();
        }
        if (envVariable != null && !envVariable.isBlank()) {
            return envVariable.trim();
        }
        return new File(userHome, "Downloads" + File.separator + "DataBase" + File.separator
                + "DataBase" + File.separator + "MyDatabase").getPath();
    }
}
