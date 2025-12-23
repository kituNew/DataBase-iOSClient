package ru.open.cu.student.tests.stages;

import ru.open.cu.student.sql.lexer.SqlLexer;
import ru.open.cu.student.sql.lexer.Token;
import ru.open.cu.student.sql.lexer.TokenType;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.util.List;

public class LexerStageTest {

    @Test("tokenizes basic SELECT with predicates and strings")
    public void testTokenizeSelect() {
        String sql = "SELECT * FROM users WHERE id >= 2 AND name != 'A\\'lice';";
        List<Token> t = new SqlLexer().tokenize(sql);

        // sanity: ends with EOF
        Assertions.assertEquals(TokenType.EOF, t.get(t.size() - 1).type());

        // Check a few key tokens in order
        Assertions.assertEquals(TokenType.SELECT, t.get(0).type());
        Assertions.assertEquals(TokenType.STAR, t.get(1).type());
        Assertions.assertEquals(TokenType.FROM, t.get(2).type());
        Assertions.assertEquals(TokenType.IDENT, t.get(3).type());
        Assertions.assertEquals("users", t.get(3).lexeme());

        // WHERE id >= 2 AND name != 'A\'lice'
        int wherePos = indexOf(t, TokenType.WHERE);
        Assertions.assertTrue(wherePos > 0, "WHERE token should exist");
        Assertions.assertEquals(TokenType.IDENT, t.get(wherePos + 1).type());
        Assertions.assertEquals("id", t.get(wherePos + 1).lexeme());
        Assertions.assertEquals(TokenType.GTE, t.get(wherePos + 2).type());
        Assertions.assertEquals(TokenType.NUMBER, t.get(wherePos + 3).type());
        Assertions.assertEquals("2", t.get(wherePos + 3).lexeme());
        Assertions.assertEquals(TokenType.AND, t.get(wherePos + 4).type());
        Assertions.assertEquals("name", t.get(wherePos + 5).lexeme());
        Assertions.assertEquals(TokenType.NEQ, t.get(wherePos + 6).type());
        Assertions.assertEquals(TokenType.STRING, t.get(wherePos + 7).type());
        Assertions.assertEquals("A'lice", t.get(wherePos + 7).lexeme());
        Assertions.assertEquals(TokenType.SEMICOLON, t.get(wherePos + 8).type());
    }

    @Test("rejects unexpected characters")
    public void testLexerError() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new SqlLexer().tokenize("SELECT @ FROM t"));
    }

    private static int indexOf(List<Token> t, TokenType type) {
        for (int i = 0; i < t.size(); i++) if (t.get(i).type() == type) return i;
        return -1;
    }
}
