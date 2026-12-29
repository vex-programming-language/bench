/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/structures/LruCacheBench.vex (1M ops).
 */

use std::time::Instant;

fn main() {
    let cap: usize = 4096;
    let key_space: usize = 8192;
    let ops: u32 = 1_000_000;
    let none: u32 = u32::MAX;

    let mut key_to_slot = vec![0u32; key_space];
    let mut slot_key = vec![0u32; cap];
    let mut slot_val = vec![0u64; cap];
    let mut prev = vec![none; cap];
    let mut next = vec![none; cap];

    let t0 = Instant::now();
    let mut head: u32 = none;
    let mut tail: u32 = none;
    let mut used: usize = 0;
    let mut hits: u64 = 0;
    let mut val_sum: u64 = 0;
    let mut state: u64 = 0x7F4A_7C15_9E37_79B9;

    for op in 0..ops {
        state = state
            .wrapping_mul(6_364_136_223_846_793_005)
            .wrapping_add(1_442_695_040_888_963_407);
        let key = if (state & 3) != 0 {
            ((state >> 8) & 2047) as usize
        } else {
            ((state >> 8) & 8191) as usize
        };
        let enc = key_to_slot[key];
        if enc != 0 {
            let s = (enc - 1) as usize;
            hits += 1;
            val_sum = val_sum.wrapping_add(slot_val[s]);
            if s as u32 != head {
                let p = prev[s];
                let nx = next[s];
                if p != none { next[p as usize] = nx; }
                if nx != none { prev[nx as usize] = p; } else { tail = p; }
                prev[s] = none;
                next[s] = head;
                if head != none { prev[head as usize] = s as u32; }
                head = s as u32;
            }
        } else {
            let s: usize;
            if used < cap {
                s = used;
                used += 1;
            } else {
                s = tail as usize;
                key_to_slot[slot_key[s] as usize] = 0;
                let p = prev[s];
                tail = p;
                if p != none { next[p as usize] = none; } else { head = none; }
            }
            slot_key[s] = key as u32;
            slot_val[s] = (key as u64) * 131 + op as u64;
            key_to_slot[key] = (s + 1) as u32;
            prev[s] = none;
            next[s] = head;
            if head != none { prev[head as usize] = s as u32; } else { tail = s as u32; }
            head = s as u32;
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = val_sum ^ hits.wrapping_mul(1_000_003) ^ ((head as u64) << 16) ^ (tail as u64);
    println!("{}", elapsed_ns);
    println!("{}", check);
}
