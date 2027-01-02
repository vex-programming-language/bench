/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/SwitchSparseBench.vex (1M sparse switches).
 */

public class SwitchSparseBench {
    static final int[] KEYS = {
        0x0011, 0x0037, 0x0105, 0x0409, 0x0813, 0x1027, 0x2041, 0x3119,
        0x4444, 0x6003, 0x7777, 0x9001, 0x0002, 0x1234, 0x5555, 0xAAAA
    };

    public static long run() {
        long state = 0x9E3779B97F4A7C15L;
        long acc = 0L;
        for (int i = 0; i < 1_000_000; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int k = KEYS[(int) ((state >>> 28) & 15L)];
            switch (k) {
                case 0x0011: acc += 11L; break;
                case 0x0037: acc ^= 37L; break;
                case 0x0105: acc += 105L; break;
                case 0x0409: acc = acc * 3L + 9L; break;
                case 0x0813: acc ^= (acc >>> 4); break;
                case 0x1027: acc += 27L; break;
                case 0x2041: acc -= 41L; break;
                case 0x3119: acc ^= 119L; break;
                case 0x4444: acc += i; break;
                case 0x6003: acc = acc * 5L + 3L; break;
                case 0x7777: acc ^= i; break;
                case 0x9001: acc += 9001L; break;
                default: acc += 1L; break;
            }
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
