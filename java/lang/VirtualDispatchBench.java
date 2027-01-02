/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/VirtualDispatchBench.vex (1M vcalls).
 */

public class VirtualDispatchBench {
    abstract static class DispatchOp {
        abstract long apply(long acc, long x);
    }

    static final class OpAdd extends DispatchOp {
        @Override long apply(long acc, long x) {
            return acc + x + 7L;
        }
    }

    static final class OpXor extends DispatchOp {
        @Override long apply(long acc, long x) {
            return acc ^ (x * 3L + 11L);
        }
    }

    static final class OpMul extends DispatchOp {
        @Override long apply(long acc, long x) {
            return acc * 3L + x;
        }
    }

    static final class OpShift extends DispatchOp {
        @Override long apply(long acc, long x) {
            return (acc ^ (acc >>> 5)) + x;
        }
    }

    public static long run(DispatchOp[] ops) {
        long acc = 1L;
        for (int i = 0; i < 1_000_000; i++) {
            acc = ops[i & 3].apply(acc, (long) i);
        }
        return acc;
    }

    public static long run() {
        DispatchOp[] ops = {new OpAdd(), new OpXor(), new OpMul(), new OpShift()};
        return run(ops);
    }

    public static void main(String[] args) {
        DispatchOp[] ops = {new OpAdd(), new OpXor(), new OpMul(), new OpShift()};
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(ops);
        }
        long t0 = System.nanoTime();
        long check = run(ops);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
