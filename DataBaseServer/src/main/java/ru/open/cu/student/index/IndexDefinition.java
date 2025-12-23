package ru.open.cu.student.index;

import ru.open.cu.student.memory.model.DataType;

import java.util.Objects;

public class IndexDefinition {
    private final String name;
    private final String tableName;
    private final String columnName;
    private final IndexType type;
    private final DataType columnType;

    public IndexDefinition(String name, String tableName, String columnName, IndexType type, DataType columnType) {
        this.name = Objects.requireNonNull(name, "name");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
        this.columnName = Objects.requireNonNull(columnName, "columnName");
        this.type = Objects.requireNonNull(type, "type");
        this.columnType = Objects.requireNonNull(columnType, "columnType");
    }

    public String getName() { return name; }
    public String getTableName() { return tableName; }
    public String getColumnName() { return columnName; }
    public IndexType getType() { return type; }
    public DataType getColumnType() { return columnType; }

    @Override
    public String toString() {
        return "Index{" + name + " ON " + tableName + "(" + columnName + ") " + type + "}";
    }
}
