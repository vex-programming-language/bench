/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/MatrixBench.vex (1,000,000 mat4*vec4).
 */

public class MatrixBench {
    public static long run(int count) {
        final double m00 = 0.866, m01 = -0.5,  m02 = 0.1,  m03 = 1.25;
        final double m10 = 0.5,   m11 = 0.866, m12 = -0.2, m13 = -0.75;
        final double m20 = -0.1,  m21 = 0.2,   m22 = 0.95, m23 = 0.5;
        final double m30 = 0.0,   m31 = 0.0,   m32 = 0.0,  m33 = 1.0;

        double sumX = 0.0;
        double sumY = 0.0;
        double sumZ = 0.0;
        for (int i = 0; i < count; i++) {
            double vx = (double) (i & 255) * 0.01;
            double vy = (double) ((i * 3) & 255) * 0.01;
            double vz = (double) ((i * 7) & 255) * 0.01;
            double vw = 1.0;
            double rx = m00 * vx + m01 * vy + m02 * vz + m03 * vw;
            double ry = m10 * vx + m11 * vy + m12 * vz + m13 * vw;
            double rz = m20 * vx + m21 * vy + m22 * vz + m23 * vw;
            double rw = m30 * vx + m31 * vy + m32 * vz + m33 * vw;
            sumX += rx;
            sumY += ry;
            sumZ += rz + rw;
        }
        return (long) (sumX * 10.0) + (long) (sumY * 10.0) + (long) (sumZ * 10.0);
    }

    public static long run() {
        return run(1_000_000);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(1_000_000);
        }
        long t0 = System.nanoTime();
        long check = run(1_000_000);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
