package ru.open.cu.student.sql.semantic;

import ru.open.cu.student.catalog.model.ColumnDefinition;

import java.util.List;

public record QTCreateTable(String tableName, List<ColumnDefinition> columns) implements QueryTree {
}
