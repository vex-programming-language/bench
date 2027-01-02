/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/MinHeapBench.vex (1M heap ops).
 */

public class MinHeapBench {
    public static long run(long[] heap) {
        final int cap = heap.length;
        int size = 0;
        long state = 0x243F6A8885A308D3L;
        for (int i = 0; i < cap; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int cur = size++;
            heap[cur] = state;
            while (cur > 0) {
                int parent = (cur - 1) >>> 1;
                if (Long.compareUnsigned(heap[parent], heap[cur]) <= 0) {
                    break;
                }
                long tmp = heap[parent];
                heap[parent] = heap[cur];
                heap[cur] = tmp;
                cur = parent;
            }
        }

        long acc = 0L;
        long prev = 0L;
        long ok = 1L;
        for (int i = 0; i < cap; i++) {
            long top = heap[0];
            if (i > 0 && Long.compareUnsigned(top, prev) < 0) {
                ok = 0L;
            }
            prev = top;
            acc ^= top + (long) i * 131L;
            size--;
            if (size > 0) {
                heap[0] = heap[size];
                int cur = 0;
                for (;;) {
                    int left = (cur << 1) + 1;
                    if (left >= size) {
                        break;
                    }
                    int smallest = left;
                    int right = left + 1;
                    if (right < size && Long.compareUnsigned(heap[right], heap[left]) < 0) {
                        smallest = right;
                    }
                    if (Long.compareUnsigned(heap[cur], heap[smallest]) <= 0) {
                        break;
                    }
                    long tmp = heap[cur];
                    heap[cur] = heap[smallest];
                    heap[smallest] = tmp;
                    cur = smallest;
                }
            }
        }
        return acc + ok;
    }

    public static long run() {
        return run(new long[500_000]);
    }

    public static void main(String[] args) {
        long[] heap = new long[500_000];
        long sink = 0L;
        for (int w = 0; w < 3; w++) {
            sink ^= run(heap);
        }
        long t0 = System.nanoTime();
        long check = run(heap);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
