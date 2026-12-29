/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/graph/BfsBench.vex (200k V, 1M E BFS).
 */

public final class BfsBench {
    public static void main(String[] args) {
        final int vCount = 200000;
        final int deg = 5;
        final int eCount = vCount * deg;
        final int inf = -1;
        int[] adj = new int[eCount];
        int[] dist = new int[vCount];
        int[] queue = new int[vCount];

        for (int u = 0; u < vCount; u++) {
            dist[u] = inf;
            int base = u * deg;
            for (int e = 0; e < deg; e++) {
                long dst = ((long) u * 131L + (long) e * 997L + 17L) % (long) vCount;
                adj[base + e] = (int) dst;
            }
        }

        long t0 = System.nanoTime();
        int head = 0;
        int tail = 1;
        dist[0] = 0;
        queue[0] = 0;

        while (head < tail) {
            int u = queue[head++];
            int nextD = dist[u] + 1;
            int base = u * deg;
            for (int e = 0; e < deg; e++) {
                int w = adj[base + e];
                if (dist[w] == inf) {
                    dist[w] = nextD;
                    queue[tail++] = w;
                }
            }
        }
        long elapsedNs = System.nanoTime() - t0;

        long reached = 0L;
        long acc = 0L;
        for (int v = 0; v < vCount; v++) {
            if (dist[v] != inf) {
                reached++;
                acc += (long) dist[v] * (long) (v + 1);
            }
        }
        long check = acc ^ (reached * 1000003L);

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
