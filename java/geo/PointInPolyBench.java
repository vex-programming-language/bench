/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/geo/PointInPolyBench.vex (1M 2D queries).
 */

public class PointInPolyBench {
    public static long run() {
        final int verts = 16;
        final int queries = 1_000_000;
        final long[] vx = {1000, 460, 707, 190, 0, -190, -707, -460, -1000, -460, -707, -190, 0, 190, 707, 460};
        final long[] vy = {0, 190, 707, 460, 1000, 460, 707, 190, 0, -190, -707, -460, -1000, -460, -707, -190};

        long insideCount = 0L;
        long weighted = 0L;
        for (int q = 0; q < queries; q++) {
            long px = (long) ((q * 37) % 2000) - 1000L;
            long py = (long) ((q * 97 + 13) % 2000) - 1000L;
            int inside = 0;
            int j = verts - 1;
            for (int i = 0; i < verts; i++) {
                long x1 = vx[i], y1 = vy[i], x2 = vx[j], y2 = vy[j];
                if ((y1 > py) != (y2 > py)) {
                    long lhs = (px - x1) * (y2 - y1);
                    long rhs = (x2 - x1) * (py - y1);
                    if (y2 > y1) {
                        if (lhs < rhs) {
                            inside ^= 1;
                        }
                    } else {
                        if (lhs > rhs) {
                            inside ^= 1;
                        }
                    }
                }
                j = i;
            }
            if (inside == 1) {
                insideCount++;
                weighted += (long) (q & 1023);
            }
        }
        return weighted ^ (insideCount * 1000003L);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
