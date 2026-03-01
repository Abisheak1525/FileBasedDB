package com.database.engine.meta;

import java.util.ArrayList;
import java.util.List;

public class TableConstraint {
    public String table;
    public String primaryKey;
    public List<ForeignKey> foreignKeys = new ArrayList<>();
}