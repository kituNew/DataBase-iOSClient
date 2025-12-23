package ru.open.cu.student.sql.plan;

import ru.open.cu.student.catalog.model.ColumnDefinition;

import java.util.List;

public record LCreateTable(String tableName, List<ColumnDefinition> columns) implements LogicalPlan {
}
