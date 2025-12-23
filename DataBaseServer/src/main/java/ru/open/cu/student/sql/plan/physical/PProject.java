package ru.open.cu.student.sql.plan.physical;

import java.util.List;

public record PProject(List<Integer> projection, PhysicalNode child) implements PhysicalNode {
}
