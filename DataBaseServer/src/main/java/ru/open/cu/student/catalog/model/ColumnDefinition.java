package ru.open.cu.student.catalog.model;

import ru.open.cu.student.memory.model.DataType;

import java.util.Objects;

/** Column metadata (name, type, nullability). */
public class ColumnDefinition {
    private final String name;
    private final DataType type;
    private final boolean nullable;

    public ColumnDefinition(String name, DataType type, boolean nullable) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.nullable = nullable;
    }

    public String getName() {
        return name;
    }

    public DataType getType() {
        return type;
    }

    public boolean isNullable() {
        return nullable;
    }

    @Override
    public String toString() {
        return "ColumnDefinition{" +
                "name='" + name + '\'' +
                ", type=" + type +
                ", nullable=" + nullable +
                '}';
    }
}
