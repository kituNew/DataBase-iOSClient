package ru.open.cu.student.tests.stages;

import ru.open.cu.student.dbms.protocol.WireProtocol;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.io.*;

public class WireProtocolStageTest {

    @Test("writes and reads one length-prefixed frame")
    public void testRoundTrip() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(baos);
        WireProtocol.writeFrame(out, "HELLO");

        ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        DataInputStream in = new DataInputStream(bais);
        String s = WireProtocol.readFrame(in);
        Assertions.assertEquals("HELLO", s);
    }

    @Test("rejects invalid frame length")
    public void testInvalidLength() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(baos);
        out.writeInt(99_999_999); // > 16MB
        out.write(new byte[0]);
        out.flush();

        DataInputStream in = new DataInputStream(new ByteArrayInputStream(baos.toByteArray()));
        Assertions.assertThrows(IOException.class, () -> WireProtocol.readFrame(in));
    }
}
