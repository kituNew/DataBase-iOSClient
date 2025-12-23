package ru.open.cu.student.dbms.protocol;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class WireProtocol {
    private WireProtocol() {}

    public static String readFrame(DataInputStream in) throws IOException {
        try {
            int len = in.readInt();
            if (len < 0 || len > 16_777_216) {
                throw new IOException("Invalid frame length: " + len);
            }
            byte[] b = in.readNBytes(len);
            if (b.length < len) throw new EOFException("Unexpected EOF");
            return new String(b, StandardCharsets.UTF_8);
        } catch (EOFException eof) {
            return null;
        }
    }

    public static void writeFrame(DataOutputStream out, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        out.writeInt(b.length);
        out.write(b);
        out.flush();
    }
}
