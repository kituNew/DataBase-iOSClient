package ru.open.cu.student.tests.stages;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.memory.model.DataType;
import ru.open.cu.student.sql.lexer.SqlLexer;
import ru.open.cu.student.sql.parser.SqlParser;
import ru.open.cu.student.sql.plan.*;
import ru.open.cu.student.sql.semantic.*;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class PlannerStageTest {

    @Test("builds LSelectRoot(Project(Filter(SeqScan)))")
    public void testSelectPlanShape() throws Exception {
        Path dir = Files.createTempDirectory("dbms-plan-");
        PersistentCatalogManager cat = new PersistentCatalogManager(dir);
        cat.createTable("users", List.of(
                new ColumnDefinition("id", DataType.INT64, true),
                new ColumnDefinition("name", DataType.VARCHAR, true)
        ));

        var tokens = new SqlLexer().tokenize("SELECT id FROM users WHERE id = 1;");
        var ast = new SqlParser(tokens).parse();
        QueryTree qt = new SemanticAnalyzer(cat).analyze(ast);
        LogicalPlan lp = new Planner().plan(qt);

        Assertions.assertTrue(lp instanceof LSelectRoot);
        LogicalNode root = ((LSelectRoot) lp).root();
        Assertions.assertTrue(root instanceof LProject);
        LogicalNode child1 = ((LProject) root).child();
        Assertions.assertTrue(child1 instanceof LFilter);
        LogicalNode child2 = ((LFilter) child1).child();
        Assertions.assertTrue(child2 instanceof LSeqScan);
    }
}
