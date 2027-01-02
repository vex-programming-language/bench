/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/alloc/AllocEscapeBench.vex (1,000,000 escaping objects).
 */

public class AllocEscapeBench {
    static final class EscapeNode {
        long a;
        long b;
        long c;

        EscapeNode(long a, long b, long c) {
            this.a = a;
            this.b = b;
            this.c = c;
        }
    }

    public static long run(EscapeNode[] slots) {
        final int batch = 10_000;
        final int rounds = 100;
        long acc = 0L;
        for (int r = 0; r < rounds; r++) {
            long base = (long) r * (long) batch;
            for (int i = 0; i < batch; i++) {
                long v = base + i;
                slots[i] = new EscapeNode(v * 3L + 1L, v * 7L + 5L, v * 11L + 9L);
            }
            for (int i = 0; i < batch; i++) {
                EscapeNode node = slots[i];
                acc += (node.a ^ node.b) + node.c;
                slots[i] = null;
            }
        }
        return acc;
    }

    public static long run() {
        return run(new EscapeNode[10_000]);
    }

    public static void main(String[] args) {
        EscapeNode[] slots = new EscapeNode[10_000];
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(slots);
        }
        long t0 = System.nanoTime();
        long check = run(slots);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
