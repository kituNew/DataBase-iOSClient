package ru.open.cu.student.catalog.model;

import ru.open.cu.student.memory.model.DataType;

import java.util.Objects;

/**
 * Optional abstraction layer for types.
 * In this educational DBMS we map SQL types directly to DataType.
 */
public class TypeDefinition {
    private final DataType dataType;

    public TypeDefinition(DataType dataType) {
        this.dataType = Objects.requireNonNull(dataType, "dataType");
    }

    public DataType getDataType() {
        return dataType;
    }

    @Override
    public String toString() {
        return dataType.name();
    }
}
