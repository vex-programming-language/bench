/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/filesys/MultiFileReadBench.vex.
 */

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class MultiFileReadBench {
    private static final int FILE_SIZE = 16384;
    private static final Path ROOT = Path.of("/tmp/vex_bench_mfr_java");
    private static final Path[] DIRS = new Path[] {
        ROOT.resolve("d0"),
        ROOT.resolve("d1"),
        ROOT.resolve("d2"),
        ROOT.resolve("d3")
    };

    private static long fnv1a(byte[] data) {
        long h = -3750763034362895579L;
        for (int i = 0; i < data.length; i++) {
            h = (h ^ (data[i] & 0xFFL)) * 1099511628211L;
        }
        return h;
    }

    private static void setup() throws IOException {
        byte[] buf = new byte[FILE_SIZE];
        Files.createDirectories(ROOT);
        for (int d = 0; d < 4; d++) {
            Files.createDirectories(DIRS[d]);
            for (int f = 0; f < 16; f++) {
                int seed = d * 37 + f * 13 + 7;
                for (int i = 0; i < FILE_SIZE; i++) {
                    buf[i] = (byte) (((i * 31 + seed) ^ (i >>> 5)) & 255);
                }
                String name = String.format("f%02d.bin", f);
                Files.write(DIRS[d].resolve(name), buf);
            }
        }
    }

    private static void cleanup() {
        for (int d = 0; d < 4; d++) {
            for (int f = 0; f < 16; f++) {
                try {
                    Files.deleteIfExists(DIRS[d].resolve(String.format("f%02d.bin", f)));
                } catch (IOException ignored) {
                }
            }
            try {
                Files.deleteIfExists(DIRS[d]);
            } catch (IOException ignored) {
            }
        }
        try {
            Files.deleteIfExists(ROOT);
        } catch (IOException ignored) {
        }
    }

    private static long runTimed() throws IOException {
        long totalFiles = 0L;
        long totalBytes = 0L;
        long xorHash = 0L;
        for (int round = 0; round < 8; round++) {
            long roundXor = 0L;
            for (int d = 0; d < 4; d++) {
                try (DirectoryStream<Path> ds = Files.newDirectoryStream(DIRS[d])) {
                    for (Path entry : ds) {
                        byte[] content = Files.readAllBytes(entry);
                        totalBytes += (long) content.length;
                        totalFiles += 1L;
                        roundXor ^= fnv1a(content);
                    }
                }
            }
            xorHash += roundXor + (long) round;
        }
        if (totalFiles != 512L || totalBytes != 8388608L) {
            throw new IllegalStateException("unexpected counts");
        }
        return xorHash ^ totalBytes ^ (totalFiles * 1315423911L);
    }

    public static long run() {
        try {
            setup();
            return runTimed();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            cleanup();
        }
    }

    public static void main(String[] args) throws IOException {
        long check;
        long elapsedNs;
        try {
            setup();
            long sink = runTimed();
            long t0 = System.nanoTime();
            check = runTimed();
            elapsedNs = System.nanoTime() - t0;
            if (sink == 0x123456789ABCDEFL && check == 0L) {
                System.err.println("unreachable");
            }
        } finally {
            cleanup();
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
