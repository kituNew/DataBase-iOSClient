package ru.open.cu.student.sql.plan.physical;

import ru.open.cu.student.catalog.model.ColumnDefinition;

import java.util.List;

public record PCreateTable(String tableName, List<ColumnDefinition> columns) implements PhysicalPlan {
}
