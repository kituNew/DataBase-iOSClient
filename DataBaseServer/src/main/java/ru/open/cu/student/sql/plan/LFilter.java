package ru.open.cu.student.sql.plan;

import ru.open.cu.student.sql.semantic.Predicate;

public record LFilter(Predicate predicate, LogicalNode child) implements LogicalNode {
}
