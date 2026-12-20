package com.igor.jarvis;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Minimal MessagePack encoder: maps, arrays, strings and binary blobs. */
final class MsgPack {
    private MsgPack() {}

    static void writeMapHeader(ByteArrayOutputStream out, int size) {
        if (size < 16) {
            out.write(0x80 | size);
        } else {
            out.write(0xde);
            out.write((size >> 8) & 0xff);
            out.write(size & 0xff);
        }
    }

    static void writeArrayHeader(ByteArrayOutputStream out, int size) {
        if (size < 16) {
            out.write(0x90 | size);
        } else {
            out.write(0xdc);
            out.write((size >> 8) & 0xff);
            out.write(size & 0xff);
        }
    }

    static void writeString(ByteArrayOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        int len = bytes.length;
        if (len < 32) {
            out.write(0xa0 | len);
        } else if (len < 256) {
            out.write(0xd9);
            out.write(len);
        } else if (len < 65536) {
            out.write(0xda);
            out.write((len >> 8) & 0xff);
            out.write(len & 0xff);
        } else {
            out.write(0xdb);
            writeInt32(out, len);
        }
        out.write(bytes);
    }

    static void writeBin(ByteArrayOutputStream out, byte[] bytes) throws IOException {
        int len = bytes.length;
        if (len < 256) {
            out.write(0xc4);
            out.write(len);
        } else if (len < 65536) {
            out.write(0xc5);
            out.write((len >> 8) & 0xff);
            out.write(len & 0xff);
        } else {
            out.write(0xc6);
            writeInt32(out, len);
        }
        out.write(bytes);
    }

    private static void writeInt32(ByteArrayOutputStream out, int value) {
        out.write((value >> 24) & 0xff);
        out.write((value >> 16) & 0xff);
        out.write((value >> 8) & 0xff);
        out.write(value & 0xff);
    }
}
