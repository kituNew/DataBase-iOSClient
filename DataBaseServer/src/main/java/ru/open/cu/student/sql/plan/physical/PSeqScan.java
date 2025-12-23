package ru.open.cu.student.sql.plan.physical;

import ru.open.cu.student.catalog.model.TableDefinition;

public record PSeqScan(TableDefinition table) implements PhysicalNode {
}
