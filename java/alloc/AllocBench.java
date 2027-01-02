/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/alloc/AllocBench.vex (1,000,000 objects).
 */

public class AllocBench {
    static final class AllocNode {
        long a;
        long b;
        long c;

        AllocNode(long a, long b, long c) {
            this.a = a;
            this.b = b;
            this.c = c;
        }
    }

    static AllocNode makeNode(long a, long b, long c) {
        return new AllocNode(a, b, c);
    }

    static long mixNode(AllocNode node) {
        return (node.a ^ node.b) + node.c;
    }

    public static long run() {
        long acc = 0L;
        for (int i = 0; i < 1_000_000; i++) {
            long v = i;
            AllocNode node = makeNode(v * 3L + 1L, v * 7L + 5L, v * 11L + 9L);
            acc += mixNode(node);
        }
        return acc;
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
