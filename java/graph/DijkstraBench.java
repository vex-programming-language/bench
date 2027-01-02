/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/graph/DijkstraBench.vex (100k V, 1M E).
 */

import java.util.Arrays;

public class DijkstraBench {
    public static long run(int[] adjDst, int[] adjW, long[] dist, long[] heapDist, int[] heapNode) {
        final int vCount = 100_000;
        final int deg = 10;
        final int heapCap = 1_200_000;
        final long inf = 0x3FFFFFFFFFFFFFFFL;

        Arrays.fill(dist, inf);
        dist[0] = 0L;
        heapDist[0] = 0L;
        heapNode[0] = 0;
        int hSize = 1;

        while (hSize > 0) {
            long d = heapDist[0];
            int u = heapNode[0];
            hSize--;
            if (hSize > 0) {
                heapDist[0] = heapDist[hSize];
                heapNode[0] = heapNode[hSize];
                int cur = 0;
                for (;;) {
                    int left = (cur << 1) + 1;
                    if (left >= hSize) {
                        break;
                    }
                    int smallest = left;
                    int right = left + 1;
                    if (right < hSize && heapDist[right] < heapDist[left]) {
                        smallest = right;
                    }
                    if (heapDist[cur] <= heapDist[smallest]) {
                        break;
                    }
                    long td = heapDist[cur]; heapDist[cur] = heapDist[smallest]; heapDist[smallest] = td;
                    int tn = heapNode[cur]; heapNode[cur] = heapNode[smallest]; heapNode[smallest] = tn;
                    cur = smallest;
                }
            }
            if (d > dist[u]) {
                continue;
            }
            int base = u * deg;
            for (int e = 0; e < deg; e++) {
                int v = adjDst[base + e];
                long nd = d + (long) adjW[base + e];
                if (nd < dist[v]) {
                    dist[v] = nd;
                    if (hSize < heapCap) {
                        int cur = hSize++;
                        heapDist[cur] = nd;
                        heapNode[cur] = v;
                        while (cur > 0) {
                            int parent = (cur - 1) >>> 1;
                            if (heapDist[parent] <= heapDist[cur]) {
                                break;
                            }
                            long td = heapDist[parent]; heapDist[parent] = heapDist[cur]; heapDist[cur] = td;
                            int tn = heapNode[parent]; heapNode[parent] = heapNode[cur]; heapNode[cur] = tn;
                            cur = parent;
                        }
                    }
                }
            }
        }

        long reached = 0L;
        long acc = 0L;
        for (int v = 0; v < vCount; v++) {
            if (dist[v] != inf) {
                reached++;
                acc += dist[v] ^ ((long) v * 131L);
            }
        }
        return acc ^ (reached * 1000003L);
    }

    public static long run() {
        final int vCount = 100_000;
        final int deg = 10;
        final int eCount = vCount * deg;
        int[] adjDst = new int[eCount];
        int[] adjW = new int[eCount];
        long[] dist = new long[vCount];
        long[] heapDist = new long[1_200_000];
        int[] heapNode = new int[1_200_000];
        for (int u = 0; u < vCount; u++) {
            int base = u * deg;
            for (int e = 0; e < deg; e++) {
                long dst = ((long) u * 73L + (long) e * 1009L + 31L) % (long) vCount;
                int w = ((u + e * 17) & 63) + 1;
                adjDst[base + e] = (int) dst;
                adjW[base + e] = w;
            }
        }
        return run(adjDst, adjW, dist, heapDist, heapNode);
    }

    public static void main(String[] args) {
        final int vCount = 100_000;
        final int deg = 10;
        final int eCount = vCount * deg;
        int[] adjDst = new int[eCount];
        int[] adjW = new int[eCount];
        long[] dist = new long[vCount];
        long[] heapDist = new long[1_200_000];
        int[] heapNode = new int[1_200_000];
        for (int u = 0; u < vCount; u++) {
            int base = u * deg;
            for (int e = 0; e < deg; e++) {
                long dst = ((long) u * 73L + (long) e * 1009L + 31L) % (long) vCount;
                int w = ((u + e * 17) & 63) + 1;
                adjDst[base + e] = (int) dst;
                adjW[base + e] = w;
            }
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(adjDst, adjW, dist, heapDist, heapNode);
        }
        long t0 = System.nanoTime();
        long check = run(adjDst, adjW, dist, heapDist, heapNode);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
