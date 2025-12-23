package ru.open.cu.student.sql.plan.physical;

import ru.open.cu.student.catalog.model.TableDefinition;

public record PCreateIndex(String indexName, TableDefinition table, String columnName) implements PhysicalPlan {
}
