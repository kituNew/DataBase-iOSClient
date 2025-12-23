package ru.open.cu.student.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Row {
    private final List<Object> values;

    public Row(List<Object> values) {
        this.values = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(values, "values")));
    }

    public List<Object> values() {
        return values;
    }

    public Object get(int idx) {
        return values.get(idx);
    }

    @Override
    public String toString() {
        return values.toString();
    }
}
