/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/UnionFindBench.vex (1M DSU ops).
 */

import java.util.Arrays;

public class UnionFindBench {
    public static long run(int[] parent, byte[] rank) {
        final int n = parent.length;
        final int ops = 500_000;
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        Arrays.fill(rank, (byte) 0);

        long state = 0xD1B54A32D192ED03L;
        long merges = 0L;
        for (int i = 0; i < ops; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int x = (int) ((state >>> 16) % (long) n);
            state = state * 6364136223846793005L + 1442695040888963407L;
            int y = (int) ((state >>> 16) % (long) n);

            while (parent[x] != x) {
                int gp = parent[parent[x]];
                parent[x] = gp;
                x = gp;
            }
            while (parent[y] != y) {
                int gp = parent[parent[y]];
                parent[y] = gp;
                y = gp;
            }
            if (x != y) {
                int rx = rank[x] & 0xFF;
                int ry = rank[y] & 0xFF;
                if (rx < ry) {
                    parent[x] = y;
                } else if (rx > ry) {
                    parent[y] = x;
                } else {
                    parent[y] = x;
                    rank[x] = (byte) (rx + 1);
                }
                merges++;
            }
        }

        long rootSum = 0L;
        for (int i = 0; i < ops; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int x = (int) ((state >>> 16) % (long) n);
            while (parent[x] != x) {
                int gp = parent[parent[x]];
                parent[x] = gp;
                x = gp;
            }
            rootSum += x;
        }
        return rootSum ^ (merges * 1000003L);
    }

    public static long run() {
        return run(new int[250_000], new byte[250_000]);
    }

    public static void main(String[] args) {
        int[] parent = new int[250_000];
        byte[] rank = new byte[250_000];
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(parent, rank);
        }
        long t0 = System.nanoTime();
        long check = run(parent, rank);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
