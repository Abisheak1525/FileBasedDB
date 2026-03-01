package com.database.engine.model;

import java.util.List;
import java.util.Objects;

public class GroupKey {

    private final List<String> values;

    public GroupKey(List<String> values) {
        this.values = values;
    }

    public List<String> values() {
        return values;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GroupKey)) return false;
        GroupKey other = (GroupKey) o;
        return values.equals(other.values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values);
    }
}
