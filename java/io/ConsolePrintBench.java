/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/io/ConsolePrintBench.vex (1,000,000 prints).
 */

import java.io.BufferedOutputStream;
import java.io.IOException;

public class ConsolePrintBench {
    public static long run() throws IOException {
        BufferedOutputStream out = new BufferedOutputStream(System.out, 8192);
        byte[] x = {'x'};
        for (int i = 0; i < 1_000_000; i++) {
            out.write(x, 0, 1);
        }
        out.flush();
        return 1_000_000L;
    }

    public static void main(String[] args) throws IOException {
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        System.out.println();
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
