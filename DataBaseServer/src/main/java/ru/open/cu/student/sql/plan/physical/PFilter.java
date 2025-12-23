package ru.open.cu.student.sql.plan.physical;

import ru.open.cu.student.sql.semantic.Predicate;

public record PFilter(Predicate predicate, PhysicalNode child) implements PhysicalNode {
}
