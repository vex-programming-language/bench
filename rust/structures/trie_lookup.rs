/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/structures/TrieLookupBench.vex (1M lookups).
 */

use std::time::Instant;

fn main() {
    let max_nodes: usize = 40_000;
    let alpha: usize = 16;
    let child_len: usize = max_nodes * alpha;
    let key_count: u32 = 4096;
    let queries: u32 = 1_000_000;

    let mut child = vec![0u32; child_len];
    let mut val = vec![0u32; max_nodes];

    let mut node_count: u32 = 1;
    for k in 0..key_count {
        let mut cur: usize = 0;
        let code = (k as u64).wrapping_mul(2_654_435_761) ^ 0xA5A5_A5A5;
        for d in 0..8 {
            let sym = ((code >> (d * 4)) & 15) as usize;
            let edge = cur * alpha + sym;
            let mut nxt = child[edge];
            if nxt == 0 {
                nxt = node_count;
                node_count += 1;
                child[edge] = nxt;
            }
            cur = nxt as usize;
        }
        val[cur] = k + 1;
    }

    let t0 = Instant::now();
    let mut hits: u64 = 0;
    let mut val_sum: u64 = 0;
    let mut state: u64 = 0x3C6E_F372_FE94_F82B;
    for q in 0..queries {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let k = (state >> 20) & 4095;
        let mut code = k.wrapping_mul(2_654_435_761) ^ 0xA5A5_A5A5;
        if (q & 1) == 1 {
            code ^= 0x0F00;
        }
        let mut cur: usize = 0;
        let mut found = true;
        for d in 0..8 {
            let sym = ((code >> (d * 4)) & 15) as usize;
            let nxt = child[cur * alpha + sym];
            if nxt == 0 {
                found = false;
                break;
            }
            cur = nxt as usize;
        }
        if found && val[cur] != 0 {
            hits += 1;
            val_sum = val_sum.wrapping_add(val[cur] as u64);
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = val_sum ^ hits.wrapping_mul(1_000_003) ^ (node_count as u64);
    println!("{}", elapsed_ns);
    println!("{}", check);
}
