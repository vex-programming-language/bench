/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/graph/BfsBench.vex (200k V, 1M E BFS).
 */

use std::time::Instant;

fn main() {
    let v_count: usize = 200_000;
    let deg: usize = 5;
    let e_count: usize = v_count * deg;
    let inf: u32 = u32::MAX;
    let mut adj = vec![0u32; e_count];
    let mut dist = vec![inf; v_count];
    let mut queue = vec![0u32; v_count];

    for u in 0..v_count {
        let base = u * deg;
        for e in 0..deg {
            let dst = ((u as u64) * 131 + (e as u64) * 997 + 17) % (v_count as u64);
            adj[base + e] = dst as u32;
        }
    }

    let t0 = Instant::now();
    let mut head: usize = 0;
    let mut tail: usize = 1;
    dist[0] = 0;
    queue[0] = 0;

    while head < tail {
        let u = queue[head] as usize;
        head += 1;
        let next_d = dist[u] + 1;
        let base = u * deg;
        for e in 0..deg {
            let w = adj[base + e] as usize;
            if dist[w] == inf {
                dist[w] = next_d;
                queue[tail] = w as u32;
                tail += 1;
            }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let mut reached: u64 = 0;
    let mut acc: u64 = 0;
    for v in 0..v_count {
        if dist[v] != inf {
            reached += 1;
            acc = acc.wrapping_add((dist[v] as u64).wrapping_mul((v + 1) as u64));
        }
    }
    let check = acc ^ reached.wrapping_mul(1_000_003);

    println!("{}", elapsed_ns);
    println!("{}", check);
}
