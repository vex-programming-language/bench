/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/structures/MinHeapBench.vex (1M heap ops).
 */

use std::time::Instant;

fn main() {
    let cap: usize = 500_000;
    let mut heap = vec![0u64; cap];

    let t0 = Instant::now();
    let mut size: usize = 0;
    let mut state: u64 = 0x243F_6A88_85A3_08D3;
    for _ in 0..cap {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let mut cur = size;
        heap[cur] = state;
        size += 1;
        while cur > 0 {
            let parent = (cur - 1) >> 1;
            if heap[parent] <= heap[cur] {
                break;
            }
            heap.swap(parent, cur);
            cur = parent;
        }
    }

    let mut acc: u64 = 0;
    let mut prev: u64 = 0;
    let mut ok: u64 = 1;
    for i in 0..cap {
        let top = heap[0];
        if i > 0 && top < prev {
            ok = 0;
        }
        prev = top;
        acc ^= top.wrapping_add((i as u64).wrapping_mul(131));
        size -= 1;
        if size > 0 {
            heap[0] = heap[size];
            let mut cur: usize = 0;
            loop {
                let left = (cur << 1) + 1;
                if left >= size {
                    break;
                }
                let mut smallest = left;
                let right = left + 1;
                if right < size && heap[right] < heap[left] {
                    smallest = right;
                }
                if heap[cur] <= heap[smallest] {
                    break;
                }
                heap.swap(cur, smallest);
                cur = smallest;
            }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = acc.wrapping_add(ok);
    println!("{}", elapsed_ns);
    println!("{}", check);
}
