/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/crypto/HashBench.vex (1,000,000 ChaCha20 QR).
 */

public class HashBench {
    private static long runArx(int rounds) {
        int a = 1634760805;
        int b = 857760878;
        int c = 2036477234;
        int d = 1797285236;

        for (int i = 0; i < rounds; i++) {
            a = a + b;
            d = Integer.rotateLeft(d ^ a, 16);
            c = c + d;
            b = Integer.rotateLeft(b ^ c, 12);
            a = a + b;
            d = Integer.rotateLeft(d ^ a, 8);
            c = c + d;
            b = Integer.rotateLeft(b ^ c, 7);
            a ^= i;
        }
        return (Integer.toUnsignedLong(a ^ b) << 32) | Integer.toUnsignedLong(c ^ d);
    }

    public static void main(String[] args) {
        int rounds = 1_000_000;
        long t0 = System.nanoTime();
        long check = runArx(rounds);
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
