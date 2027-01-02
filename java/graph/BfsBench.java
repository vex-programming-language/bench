/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/graph/BfsBench.vex (200k V, 1M E BFS).
 */

import java.util.Arrays;

public final class BfsBench {
    private static final int V_COUNT = 200000;
    private static final int DEG = 5;
    private static final int INF = -1;
    private static final int[] ADJ = new int[V_COUNT * DEG];
    private static final int[] DIST = new int[V_COUNT];
    private static final int[] QUEUE = new int[V_COUNT];

    static {
        for (int u = 0; u < V_COUNT; u++) {
            int base = u * DEG;
            for (int e = 0; e < DEG; e++) {
                long dst = ((long) u * 131L + (long) e * 997L + 17L) % (long) V_COUNT;
                ADJ[base + e] = (int) dst;
            }
        }
    }

    private static void bfsKernel() {
        int[] adj = ADJ;
        int[] dist = DIST;
        int[] queue = QUEUE;
        int head = 0;
        int tail = 1;
        dist[0] = 0;
        queue[0] = 0;

        while (head < tail) {
            int u = queue[head++];
            int nextD = dist[u] + 1;
            int base = u * DEG;
            for (int e = 0; e < DEG; e++) {
                int w = adj[base + e];
                if (dist[w] == INF) {
                    dist[w] = nextD;
                    queue[tail++] = w;
                }
            }
        }
    }

    private static long checksum() {
        long reached = 0L;
        long acc = 0L;
        for (int v = 0; v < V_COUNT; v++) {
            if (DIST[v] != INF) {
                reached++;
                acc += (long) DIST[v] * (long) (v + 1);
            }
        }
        return acc ^ (reached * 1000003L);
    }

    public static long run() {
        Arrays.fill(DIST, INF);
        bfsKernel();
        return checksum();
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            Arrays.fill(DIST, INF);
            bfsKernel();
            sink ^= DIST[V_COUNT - 1];
        }
        Arrays.fill(DIST, INF);
        long t0 = System.nanoTime();
        bfsKernel();
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum();
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
