package com.database.engine.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;

import org.junit.jupiter.api.Test;

class DatabaseConfigTest {

    @Test
    void systemPropertyWins() {
        assertEquals("C:\\data\\db", DatabaseConfig.resolveDirectory("C:\\data\\db", "env-dir", "home"));
    }

    @Test
    void environmentVariableIsUsedWhenNoSystemProperty() {
        assertEquals("env-dir", DatabaseConfig.resolveDirectory(null, "env-dir", "home"));
        assertEquals("env-dir", DatabaseConfig.resolveDirectory("  ", "env-dir", "home"));
    }

    @Test
    void defaultIsUnderUserHome() {
        String expected = new File("home", "Downloads" + File.separator + "DataBase" + File.separator
                + "DataBase" + File.separator + "MyDatabase").getPath();
        assertEquals(expected, DatabaseConfig.resolveDirectory(null, null, "home"));
    }
}
