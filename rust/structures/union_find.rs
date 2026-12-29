/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/structures/UnionFindBench.vex (1M DSU ops).
 */

use std::time::Instant;

fn main() {
    let n: usize = 250_000;
    let ops: u32 = 500_000;
    let mut parent: Vec<u32> = (0..n as u32).collect();
    let mut rank = vec![0u8; n];

    let t0 = Instant::now();
    let mut state: u64 = 0xD1B5_4A32_D192_ED03;
    let mut merges: u64 = 0;
    let n64 = n as u64;
    for _ in 0..ops {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let mut x = ((state >> 16) % n64) as usize;
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let mut y = ((state >> 16) % n64) as usize;

        while parent[x] as usize != x {
            let p = parent[x] as usize;
            let gp = parent[p];
            parent[x] = gp;
            x = gp as usize;
        }
        while parent[y] as usize != y {
            let p = parent[y] as usize;
            let gp = parent[p];
            parent[y] = gp;
            y = gp as usize;
        }
        if x != y {
            let rx = rank[x];
            let ry = rank[y];
            if rx < ry {
                parent[x] = y as u32;
            } else if rx > ry {
                parent[y] = x as u32;
            } else {
                parent[y] = x as u32;
                rank[x] = rx + 1;
            }
            merges += 1;
        }
    }

    let mut root_sum: u64 = 0;
    for _ in 0..ops {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let mut x = ((state >> 16) % n64) as usize;
        while parent[x] as usize != x {
            let p = parent[x] as usize;
            let gp = parent[p];
            parent[x] = gp;
            x = gp as usize;
        }
        root_sum = root_sum.wrapping_add(x as u64);
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = root_sum ^ merges.wrapping_mul(1_000_003);
    println!("{}", elapsed_ns);
    println!("{}", check);
}
