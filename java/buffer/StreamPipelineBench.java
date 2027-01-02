/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/buffer/StreamPipelineBench.vex (16 MiB chunked pipeline).
 */

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class StreamPipelineBench {
    static long transformChunk(byte[] chunk, int n, int chunkKey) {
        long acc = 0L;
        int mask = chunkKey & 255;
        for (int i = 0; i < n; i++) {
            int v = (((chunk[i] & 0xFF) ^ mask) + 17) & 255;
            chunk[i] = (byte) v;
            acc = acc * 31L + (long) v;
        }
        return acc;
    }

    public static long run() throws IOException {
        Path inPath = Path.of("/tmp/vex_bench_pipe_in_java.bin");
        Path outPath = Path.of("/tmp/vex_bench_pipe_out_java.bin");
        final int chunkSize = 65536;
        final int chunksPerRound = 64;
        byte[] chunk = new byte[chunkSize];

        try (FileOutputStream initOut = new FileOutputStream(inPath.toFile())) {
            for (int c = 0; c < chunksPerRound; c++) {
                for (int i = 0; i < chunkSize; i++) {
                    chunk[i] = (byte) (((i * 19 + c * 7 + 3) ^ (i >>> 4)) & 255);
                }
                initOut.write(chunk, 0, chunkSize);
            }
        }

        long totalAcc = 0L;
        long totalBytes = 0L;
        for (int round = 0; round < 4; round++) {
            try (FileInputStream rfd = new FileInputStream(inPath.toFile());
                 FileOutputStream wfd = new FileOutputStream(outPath.toFile())) {
                int cIdx = 0;
                int got;
                while ((got = rfd.read(chunk, 0, chunkSize)) > 0) {
                    totalAcc ^= transformChunk(chunk, got, cIdx + round * 13);
                    wfd.write(chunk, 0, got);
                    totalBytes += got;
                    cIdx++;
                }
            }
        }

        Files.deleteIfExists(inPath);
        Files.deleteIfExists(outPath);
        return totalAcc ^ totalBytes;
    }

    public static void main(String[] args) throws IOException {
        Path inPath = Path.of("/tmp/vex_bench_pipe_in_java.bin");
        Path outPath = Path.of("/tmp/vex_bench_pipe_out_java.bin");
        final int chunkSize = 65536;
        final int chunksPerRound = 64;
        byte[] chunk = new byte[chunkSize];

        try (FileOutputStream initOut = new FileOutputStream(inPath.toFile())) {
            for (int c = 0; c < chunksPerRound; c++) {
                for (int i = 0; i < chunkSize; i++) {
                    chunk[i] = (byte) (((i * 19 + c * 7 + 3) ^ (i >>> 4)) & 255);
                }
                initOut.write(chunk, 0, chunkSize);
            }
        }

        // 1 warmup pass on transformChunk + IO
        long sink = 0L;
        for (int w = 0; w < 1; w++) {
            try (FileInputStream rfd = new FileInputStream(inPath.toFile());
                 FileOutputStream wfd = new FileOutputStream(outPath.toFile())) {
                int cIdx = 0;
                int got;
                while ((got = rfd.read(chunk, 0, chunkSize)) > 0) {
                    sink ^= transformChunk(chunk, got, cIdx);
                    wfd.write(chunk, 0, got);
                    cIdx++;
                }
            }
        }

        long t0 = System.nanoTime();
        long totalAcc = 0L;
        long totalBytes = 0L;
        for (int round = 0; round < 4; round++) {
            try (FileInputStream rfd = new FileInputStream(inPath.toFile());
                 FileOutputStream wfd = new FileOutputStream(outPath.toFile())) {
                int cIdx = 0;
                int got;
                while ((got = rfd.read(chunk, 0, chunkSize)) > 0) {
                    totalAcc ^= transformChunk(chunk, got, cIdx + round * 13);
                    wfd.write(chunk, 0, got);
                    totalBytes += got;
                    cIdx++;
                }
            }
        }
        long elapsedNs = System.nanoTime() - t0;

        Files.deleteIfExists(inPath);
        Files.deleteIfExists(outPath);

        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        long check = totalAcc ^ totalBytes;
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
