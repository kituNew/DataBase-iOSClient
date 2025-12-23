package ru.open.cu.student.tests.stages;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.memory.model.DataType;
import ru.open.cu.student.sql.ast.Statement;
import ru.open.cu.student.sql.lexer.SqlLexer;
import ru.open.cu.student.sql.parser.SqlParser;
import ru.open.cu.student.sql.semantic.*;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class SemanticStageTest {

    @Test("resolves projection and WHERE columns to indexes")
    public void testAnalyzeSelect() throws Exception {
        Path dir = Files.createTempDirectory("dbms-semantic-");
        PersistentCatalogManager cat = new PersistentCatalogManager(dir);
        TableDefinition users = cat.createTable("users", List.of(
                new ColumnDefinition("id", DataType.INT64, true),
                new ColumnDefinition("name", DataType.VARCHAR, true)
        ));

        Statement st = new SqlParser(new SqlLexer().tokenize(
                "SELECT * FROM users WHERE id = 10 AND name != 'Bob';"
        )).parse();

        SemanticAnalyzer sem = new SemanticAnalyzer(cat);
        QueryTree qt = sem.analyze(st);
        Assertions.assertTrue(qt instanceof QTSelect, "Expected QTSelect");

        QTSelect sel = (QTSelect) qt;
        Assertions.assertEquals(users.getName(), sel.table().getName());
        Assertions.assertEquals(List.of(0, 1), sel.projection());

        Assertions.assertNotNull(sel.predicate());
        Assertions.assertTrue(sel.predicate() instanceof PredAnd, "Expected PredAnd");
        PredAnd and = (PredAnd) sel.predicate();

        Assertions.assertTrue(and.left() instanceof PredCompare);
        PredCompare c1 = (PredCompare) and.left();
        Assertions.assertEquals(0, c1.columnIndex());
        Assertions.assertEquals(ru.open.cu.student.index.CompareOp.EQ, c1.op());
        Assertions.assertEquals(10L, c1.value());

        Assertions.assertTrue(and.right() instanceof PredCompare);
        PredCompare c2 = (PredCompare) and.right();
        Assertions.assertEquals(1, c2.columnIndex());
        Assertions.assertEquals(ru.open.cu.student.index.CompareOp.NEQ, c2.op());
        Assertions.assertEquals("Bob", c2.value());
    }

    @Test("reports unknown columns")
    public void testUnknownColumn() throws Exception {
        Path dir = Files.createTempDirectory("dbms-semantic2-");
        PersistentCatalogManager cat = new PersistentCatalogManager(dir);
        cat.createTable("users", List.of(new ColumnDefinition("id", DataType.INT64, true)));

        Statement st = new SqlParser(new SqlLexer().tokenize(
                "SELECT bad FROM users;"
        )).parse();

        SemanticAnalyzer sem = new SemanticAnalyzer(cat);
        Assertions.assertThrows(IllegalArgumentException.class, () -> sem.analyze(st));
    }
}
