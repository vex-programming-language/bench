/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/filesys/FilesysBench.vex.
 */

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class FilesysBench {
    private static final int CHUNK_SIZE = 262144;
    private static final byte[] PAYLOAD = new byte[CHUNK_SIZE];

    static {
        for (int i = 0; i < CHUNK_SIZE; i++) {
            PAYLOAD[i] = (byte) ((i * 31 + 17) & 255);
        }
    }

    public static long run() {
        Path path = Path.of("/tmp/vex_bench_fs_java.bin");
        long totalBytes = 0L;
        try {
            for (int iter = 0; iter < 64; iter++) {
                Files.write(path, PAYLOAD);
                long sz = Files.size(path);
                byte[] readBack = Files.readAllBytes(path);
                totalBytes += sz + (long) readBack.length;
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
            }
        }
        return totalBytes;
    }

    public static void main(String[] args) {
        long sink = run();
        long t0 = System.nanoTime();
        long totalBytes = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && totalBytes == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(totalBytes));
        if (totalBytes != 33554432L) {
            System.exit(1);
        }
    }
}
