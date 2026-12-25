package fr.libertywidget;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

/**
 * The part of the Liberty 5 Pro protocol we need. No Android dependency, so it is testable on a PC.
 *
 * Frame: header(5) | command(2) | total length(2, little-endian) | body | checksum(1, sum of all before).
 */
final class Proto {
    static final int ANC = 0;
    static final int TRANSPARENCY = 1;

    static final int CMD_STATE = 0x0101;
    static final int CMD_SET_MODE = 0x0681;

    /** Sound mode as reported by the earbuds (state tags 36, 37, 38). */
    static final class Mode {
        int ambient, ncMode, transport;
        int level = 5;
    }

    static final class Frame {
        int command;
        byte[] body;
    }

    static byte[] encode(int command, byte... body) {
        int len = body.length + 10;
        byte[] b = new byte[len];
        b[0] = 0x08;
        b[1] = (byte) 0xEE;
        b[5] = (byte) (command >> 8);
        b[6] = (byte) command;
        b[7] = (byte) len;
        b[8] = (byte) (len >> 8);
        System.arraycopy(body, 0, b, 9, body.length);
        b[len - 1] = sum(b, len - 1);
        return b;
    }

    /** All the sound settings travel together: resend the others unchanged. */
    static byte[] setMode(int ambient, Mode m) {
        return encode(CMD_SET_MODE, (byte) ambient, (byte) m.ncMode, (byte) 0, (byte) m.level,
                (byte) 17, (byte) m.transport, (byte) 0);
    }

    /** Returns null when the state holds no sound mode. */
    static Mode parseMode(byte[] body) {
        Mode m = null;
        int level = 5, transport = 0;
        for (int i = 0; i + 2 <= body.length; ) {
            int tag = body[i] & 0xFF, len = body[i + 1] & 0xFF, v = i + 2;
            if (v + len > body.length) break;
            if (tag == 36 && len >= 2 && (body[v] & 0xFF) <= 3) {
                m = new Mode();
                m.ambient = body[v];
                m.ncMode = body[v + 1];
            } else if (tag == 37 && len >= 1) {
                level = Math.max(1, Math.min(5, body[v]));
            } else if (tag == 38 && len >= 1) {
                transport = body[v];
            }
            i = v + len;
        }
        if (m != null) {
            m.level = level;
            m.transport = transport;
        }
        return m;
    }

    /** Reads the next valid frame, skipping garbage. */
    static Frame read(InputStream in) throws IOException {
        while (true) {
            if (next(in) != 0x09) continue;
            if (next(in) != 0xFF) continue;
            byte[] head = new byte[9];
            head[0] = 0x09;
            head[1] = (byte) 0xFF;
            for (int i = 2; i < 9; i++) head[i] = (byte) next(in);
            int len = (head[7] & 0xFF) | (head[8] & 0xFF) << 8;
            if (len < 10 || len > 4096) continue;
            byte[] all = Arrays.copyOf(head, len);
            for (int i = 9; i < len; i++) all[i] = (byte) next(in);
            if (sum(all, len - 1) != all[len - 1]) continue;
            Frame f = new Frame();
            f.command = (head[5] & 0xFF) << 8 | head[6] & 0xFF;
            f.body = Arrays.copyOfRange(all, 9, len - 1);
            return f;
        }
    }

    static byte[] await(InputStream in, int command) throws IOException {
        while (true) {
            Frame f = read(in);
            if (f.command == command) return f.body;
        }
    }

    static Mode readMode(InputStream in, OutputStream out) throws IOException {
        out.write(encode(CMD_STATE));
        out.flush();
        Mode m = parseMode(await(in, CMD_STATE));
        if (m == null) throw new IOException("mode absent de la réponse des écouteurs");
        return m;
    }

    /**
     * Sets the mode (or only reads it when target is negative) and returns the mode the earbuds
     * then really report. The caller bounds the duration by closing the socket.
     */
    static int apply(InputStream in, OutputStream out, int target) throws IOException, InterruptedException {
        Mode m = readMode(in, out);
        if (target < 0 || m.ambient == target) return m.ambient;
        out.write(setMode(target, m));
        out.flush();
        await(in, CMD_SET_MODE);
        for (int i = 0; i < 4 && m.ambient != target; i++) {
            Thread.sleep(200);
            m = readMode(in, out);
        }
        return m.ambient;
    }

    private static int next(InputStream in) throws IOException {
        int b = in.read();
        if (b < 0) throw new EOFException("connexion fermée");
        return b;
    }

    private static byte sum(byte[] b, int end) {
        int s = 0;
        for (int i = 0; i < end; i++) s += b[i];
        return (byte) s;
    }

    private Proto() {}
}
