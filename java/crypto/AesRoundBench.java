/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/crypto/AesRoundBench.vex (1M bytes AES-128).
 */

public class AesRoundBench {
    static int xtime(int a) {
        int hi = (a >>> 7) & 1;
        return ((a << 1) ^ (hi * 0x1B)) & 255;
    }

    static int rotl8(int x, int r) {
        return ((x << r) | (x >>> (8 - r))) & 255;
    }

    static byte[] buildSbox() {
        byte[] sbox = new byte[256];
        sbox[0] = (byte) 0x63;
        int p = 1;
        int q = 1;
        for (int step = 0; step < 255; step++) {
            p = (p ^ xtime(p)) & 255;
            q = (q ^ (q << 1)) & 255;
            q = (q ^ (q << 2)) & 255;
            q = (q ^ (q << 4)) & 255;
            if ((q & 0x80) != 0) {
                q = (q ^ 0x09) & 255;
            }
            int xf = q ^ rotl8(q, 1) ^ rotl8(q, 2) ^ rotl8(q, 3) ^ rotl8(q, 4);
            sbox[p & 255] = (byte) ((xf ^ 0x63) & 255);
        }
        return sbox;
    }

    public static long run(byte[] sbox) {
        final int blocks = 62500;
        byte[] st = new byte[16];
        byte[] tmp = new byte[16];
        byte[] rk = new byte[16];
        for (int i = 0; i < 16; i++) {
            st[i] = (byte) ((i * 17 + 3) & 255);
            rk[i] = (byte) ((i * 29 + 11) & 255);
        }

        for (int blk = 0; blk < blocks; blk++) {
            st[0] = (byte) (((st[0] & 0xFF) ^ (blk & 255)) & 255);
            for (int rnd = 0; rnd < 10; rnd++) {
                for (int i = 0; i < 16; i++) {
                    tmp[i] = sbox[st[i] & 0xFF];
                }
                st[0] = tmp[0]; st[1] = tmp[5]; st[2] = tmp[10]; st[3] = tmp[15];
                st[4] = tmp[4]; st[5] = tmp[9]; st[6] = tmp[14]; st[7] = tmp[3];
                st[8] = tmp[8]; st[9] = tmp[13]; st[10] = tmp[2]; st[11] = tmp[7];
                st[12] = tmp[12]; st[13] = tmp[1]; st[14] = tmp[6]; st[15] = tmp[11];

                if (rnd < 9) {
                    for (int col = 0; col < 4; col++) {
                        int c = col * 4;
                        int a0 = st[c] & 0xFF;
                        int a1 = st[c + 1] & 0xFF;
                        int a2 = st[c + 2] & 0xFF;
                        int a3 = st[c + 3] & 0xFF;
                        int t = a0 ^ a1 ^ a2 ^ a3;
                        st[c] = (byte) ((a0 ^ t ^ xtime(a0 ^ a1)) & 255);
                        st[c + 1] = (byte) ((a1 ^ t ^ xtime(a1 ^ a2)) & 255);
                        st[c + 2] = (byte) ((a2 ^ t ^ xtime(a2 ^ a3)) & 255);
                        st[c + 3] = (byte) ((a3 ^ t ^ xtime(a3 ^ a0)) & 255);
                    }
                }
                for (int i = 0; i < 16; i++) {
                    st[i] = (byte) (((st[i] & 0xFF) ^ (rk[i] & 0xFF) ^ rnd) & 255);
                }
            }
        }
        long check = 0L;
        for (int i = 0; i < 16; i++) {
            check = (check * 257L) ^ (st[i] & 0xFFL);
        }
        return check;
    }

    public static long run() {
        return run(buildSbox());
    }

    public static void main(String[] args) {
        byte[] sbox = buildSbox();
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(sbox);
        }
        long t0 = System.nanoTime();
        long check = run(sbox);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
