package ru.open.cu.student.sql.plan;

import java.util.List;

public record LProject(List<Integer> projection, LogicalNode child) implements LogicalNode {
}
