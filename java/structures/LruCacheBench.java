/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/LruCacheBench.vex (1M ops).
 */

import java.util.Arrays;

public class LruCacheBench {
    public static long run(int[] keyToSlot, int[] slotKey, long[] slotVal, int[] prev, int[] next) {
        final int cap = 4096;
        final int ops = 1_000_000;
        final int none = -1;

        Arrays.fill(keyToSlot, 0);
        Arrays.fill(prev, none);
        Arrays.fill(next, none);

        int head = none;
        int tail = none;
        int used = 0;
        long hits = 0L;
        long valSum = 0L;
        long state = 0x7F4A7C159E3779B9L;

        for (int op = 0; op < ops; op++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int key = ((state & 3L) != 0L)
                    ? (int) ((state >>> 8) & 2047L)
                    : (int) ((state >>> 8) & 8191L);
            int enc = keyToSlot[key];
            if (enc != 0) {
                int s = enc - 1;
                hits++;
                valSum += slotVal[s];
                if (s != head) {
                    int p = prev[s];
                    int nx = next[s];
                    if (p != none) {
                        next[p] = nx;
                    }
                    if (nx != none) {
                        prev[nx] = p;
                    } else {
                        tail = p;
                    }
                    prev[s] = none;
                    next[s] = head;
                    if (head != none) {
                        prev[head] = s;
                    }
                    head = s;
                }
            } else {
                int s;
                if (used < cap) {
                    s = used++;
                } else {
                    s = tail;
                    keyToSlot[slotKey[s]] = 0;
                    int p = prev[s];
                    tail = p;
                    if (p != none) {
                        next[p] = none;
                    } else {
                        head = none;
                    }
                }
                slotKey[s] = key;
                slotVal[s] = (long) key * 131L + (long) op;
                keyToSlot[key] = s + 1;
                prev[s] = none;
                next[s] = head;
                if (head != none) {
                    prev[head] = s;
                } else {
                    tail = s;
                }
                head = s;
            }
        }
        return valSum ^ (hits * 1000003L) ^ ((head & 0xFFFFFFFFL) << 16) ^ (tail & 0xFFFFFFFFL);
    }

    public static long run() {
        return run(new int[8192], new int[4096], new long[4096], new int[4096], new int[4096]);
    }

    public static void main(String[] args) {
        int[] keyToSlot = new int[8192];
        int[] slotKey = new int[4096];
        long[] slotVal = new long[4096];
        int[] prev = new int[4096];
        int[] next = new int[4096];
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(keyToSlot, slotKey, slotVal, prev, next);
        }
        long t0 = System.nanoTime();
        long check = run(keyToSlot, slotKey, slotVal, prev, next);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
