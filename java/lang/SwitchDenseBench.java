/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/SwitchDenseBench.vex (1M dense switches).
 */

public final class SwitchDenseBench {
    public static long run() {
        long state = 0x123456789ABCDEF1L;
        long acc = 0L;
        for (int i = 0; i < 1000000; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int op = (int) ((state >>> 28) & 15L);
            switch (op) {
                case 0: acc += 3L; break;
                case 1: acc ^= 0x55L; break;
                case 2: acc += (long) i; break;
                case 3: acc = acc * 3L + 1L; break;
                case 4: acc ^= (acc >>> 3); break;
                case 5: acc += 17L; break;
                case 6: acc -= 5L; break;
                case 7: acc ^= 0xAAL; break;
                case 8: acc += (acc >>> 5); break;
                case 9: acc = acc * 5L + 7L; break;
                case 10: acc ^= (long) i; break;
                case 11: acc += 31L; break;
                case 12: acc -= 13L; break;
                case 13: acc ^= (acc >>> 7); break;
                case 14: acc += 61L; break;
                default: acc ^= 0xFFL; break;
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
        long acc = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && acc == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
