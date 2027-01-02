/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/ClosureCallBench.vex (1M indirect calls).
 */

public final class ClosureCallBench {
    @FunctionalInterface
    interface MixFn {
        long apply(long acc, long x);
    }

    private static long fn0(long acc, long x) { return acc + x * 5L + 3L; }
    private static long fn1(long acc, long x) { return acc ^ (x * 7L + 19L); }
    private static long fn2(long acc, long x) { return acc * 5L + (x >>> 1); }
    private static long fn3(long acc, long x) { return (acc ^ (acc >>> 7)) + x; }

    private static volatile MixFn[] fns = new MixFn[] {
        ClosureCallBench::fn0,
        ClosureCallBench::fn1,
        ClosureCallBench::fn2,
        ClosureCallBench::fn3
    };

    public static long run() {
        MixFn[] table = fns;
        long acc = 17L;
        for (int i = 0; i < 1000000; i++) {
            MixFn cb = table[i & 3];
            acc = cb.apply(acc, (long) i);
        }
        return acc;
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long acc = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && acc == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
