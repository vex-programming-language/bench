/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/filesys/RandomPreadBench.vex.
 */

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class RandomPreadBench {
    private static final int PAGE_SIZE = 4096;
    private static final int TOTAL_PAGES = 1024;
    private static final Path PATH = Path.of("/tmp/vex_bench_rpread_java.bin");

    private static long sumPage(byte[] page, int n) {
        long s = 0L;
        for (int i = 0; i < n; i++) {
            s += (long) (page[i] & 0xFF) * (long) ((i & 63) + 1);
        }
        return s;
    }

    private static void setup() throws IOException {
        byte[] page = new byte[PAGE_SIZE];
        ByteBuffer bb = ByteBuffer.wrap(page);
        try (FileChannel ch = FileChannel.open(PATH,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {
            for (int p = 0; p < TOTAL_PAGES; p++) {
                for (int i = 0; i < PAGE_SIZE; i++) {
                    page[i] = (byte) (((i * 23 + p * 11 + 5) ^ (i >>> 3)) & 255);
                }
                bb.clear();
                while (bb.hasRemaining()) {
                    ch.write(bb);
                }
            }
        }
    }

    private static void cleanup() {
        try {
            Files.deleteIfExists(PATH);
        } catch (IOException ignored) {
        }
    }

    private static long runTimed() throws IOException {
        byte[] page = new byte[PAGE_SIZE];
        ByteBuffer bb = ByteBuffer.wrap(page);
        long acc = 0L;
        long totalBytes = 0L;
        try (FileChannel ch = FileChannel.open(PATH, StandardOpenOption.READ)) {
            long rng = 987654321L;
            for (int iter = 0; iter < 4096; iter++) {
                rng = rng * 6364136223846793005L + 1442695040888963407L;
                long pg = (rng >>> 32) & 1023L;
                long off = pg * 4096L;
                bb.clear();
                int readTotal = 0;
                while (readTotal < PAGE_SIZE) {
                    int n = ch.read(bb, off + readTotal);
                    if (n < 0) {
                        throw new IOException("unexpected EOF");
                    }
                    readTotal += n;
                }
                totalBytes += (long) readTotal;
                acc += sumPage(page, PAGE_SIZE);
            }
        }
        if (totalBytes != 16777216L) {
            throw new IllegalStateException("unexpected bytes");
        }
        return acc ^ totalBytes;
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
