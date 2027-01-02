/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/TrieLookupBench.vex (1M lookups).
 */

public class TrieLookupBench {
    static final int ALPHA = 16;

    static int buildTrie(int[] child, int[] val) {
        final int keyCount = 4096;
        int nodeCount = 1;
        for (int k = 0; k < keyCount; k++) {
            int cur = 0;
            long code = ((long) k * 2654435761L) ^ 0xA5A5A5A5L;
            for (int d = 0; d < 8; d++) {
                int sym = (int) ((code >>> (d * 4)) & 15L);
                int edge = cur * ALPHA + sym;
                int nxt = child[edge];
                if (nxt == 0) {
                    nxt = nodeCount++;
                    child[edge] = nxt;
                }
                cur = nxt;
            }
            val[cur] = k + 1;
        }
        return nodeCount;
    }

    public static long run(int[] child, int[] val, int nodeCount) {
        final int queries = 1_000_000;
        long hits = 0L;
        long valSum = 0L;
        long state = 0x3C6EF372FE94F82BL;
        for (int q = 0; q < queries; q++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int k = (int) ((state >>> 20) & 4095L);
            long code = ((long) k * 2654435761L) ^ 0xA5A5A5A5L;
            if ((q & 1) == 1) {
                code ^= 0x0F00L;
            }
            int cur = 0;
            boolean found = true;
            for (int d = 0; d < 8; d++) {
                int sym = (int) ((code >>> (d * 4)) & 15L);
                int nxt = child[cur * ALPHA + sym];
                if (nxt == 0) {
                    found = false;
                    break;
                }
                cur = nxt;
            }
            if (found && val[cur] != 0) {
                hits++;
                valSum += val[cur];
            }
        }
        return valSum ^ (hits * 1000003L) ^ (long) nodeCount;
    }

    public static long run() {
        int[] child = new int[40_000 * ALPHA];
        int[] val = new int[40_000];
        int nodeCount = buildTrie(child, val);
        return run(child, val, nodeCount);
    }

    public static void main(String[] args) {
        int[] child = new int[40_000 * ALPHA];
        int[] val = new int[40_000];
        int nodeCount = buildTrie(child, val);
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(child, val, nodeCount);
        }
        long t0 = System.nanoTime();
        long check = run(child, val, nodeCount);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
