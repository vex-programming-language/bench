/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/graph/DijkstraBench.vex (100k V, 1M E).
 */

use std::time::Instant;

fn main() {
    let v_count: usize = 100_000;
    let deg: usize = 10;
    let e_count: usize = v_count * deg;
    let heap_cap: usize = 1_200_000;
    let inf: u64 = 0x3FFF_FFFF_FFFF_FFFF;

    let mut adj_dst = vec![0u32; e_count];
    let mut adj_w = vec![0u32; e_count];
    let mut dist = vec![inf; v_count];
    let mut heap_dist = vec![0u64; heap_cap];
    let mut heap_node = vec![0u32; heap_cap];

    for u in 0..v_count {
        let base = u * deg;
        for e in 0..deg {
            let dst = ((u as u64) * 73 + (e as u64) * 1009 + 31) % (v_count as u64);
            let w = ((u + e * 17) & 63) + 1;
            adj_dst[base + e] = dst as u32;
            adj_w[base + e] = w as u32;
        }
    }

    let t0 = Instant::now();
    dist[0] = 0;
    heap_dist[0] = 0;
    heap_node[0] = 0;
    let mut h_size: usize = 1;

    while h_size > 0 {
        let d = heap_dist[0];
        let u = heap_node[0] as usize;
        h_size -= 1;
        if h_size > 0 {
            heap_dist[0] = heap_dist[h_size];
            heap_node[0] = heap_node[h_size];
            let mut cur: usize = 0;
            loop {
                let left = (cur << 1) + 1;
                if left >= h_size { break; }
                let mut smallest = left;
                let right = left + 1;
                if right < h_size && heap_dist[right] < heap_dist[left] {
                    smallest = right;
                }
                if heap_dist[cur] <= heap_dist[smallest] { break; }
                heap_dist.swap(cur, smallest);
                heap_node.swap(cur, smallest);
                cur = smallest;
            }
        }
        if d > dist[u] { continue; }
        let base = u * deg;
        for e in 0..deg {
            let v = adj_dst[base + e] as usize;
            let nd = d + adj_w[base + e] as u64;
            if nd < dist[v] {
                dist[v] = nd;
                if h_size < heap_cap {
                    let mut cur = h_size;
                    heap_dist[cur] = nd;
                    heap_node[cur] = v as u32;
                    h_size += 1;
                    while cur > 0 {
                        let parent = (cur - 1) >> 1;
                        if heap_dist[parent] <= heap_dist[cur] { break; }
                        heap_dist.swap(parent, cur);
                        heap_node.swap(parent, cur);
                        cur = parent;
                    }
                }
            }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut reached: u64 = 0;
    let mut acc: u64 = 0;
    for v in 0..v_count {
        if dist[v] != inf {
            reached += 1;
            acc = acc.wrapping_add(dist[v] ^ (v as u64).wrapping_mul(131));
        }
    }
    let check = acc ^ reached.wrapping_mul(1_000_003);

    println!("{}", elapsed_ns);
    println!("{}", check);
}
