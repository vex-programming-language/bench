/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/geo/PointInPolyBench.vex (1M 2D queries).
 */

use std::time::Instant;

fn main() {
    let verts: usize = 16;
    let queries: u32 = 1_000_000;
    let vx: [i64; 16] = [1000, 460, 707, 190, 0, -190, -707, -460, -1000, -460, -707, -190, 0, 190, 707, 460];
    let vy: [i64; 16] = [0, 190, 707, 460, 1000, 460, 707, 190, 0, -190, -707, -460, -1000, -460, -707, -190];

    let t0 = Instant::now();
    let mut inside_count: u64 = 0;
    let mut weighted: u64 = 0;
    for q in 0..queries {
        let px = ((q.wrapping_mul(37)) % 2000) as i64 - 1000;
        let py = ((q.wrapping_mul(97).wrapping_add(13)) % 2000) as i64 - 1000;
        let mut inside: u32 = 0;
        let mut j = verts - 1;
        for i in 0..verts {
            let (x1, y1, x2, y2) = (vx[i], vy[i], vx[j], vy[j]);
            if (y1 > py) != (y2 > py) {
                let lhs = (px - x1) * (y2 - y1);
                let rhs = (x2 - x1) * (py - y1);
                if y2 > y1 {
                    if lhs < rhs { inside ^= 1; }
                } else {
                    if lhs > rhs { inside ^= 1; }
                }
            }
            j = i;
        }
        if inside == 1 {
            inside_count += 1;
            weighted = weighted.wrapping_add((q & 1023) as u64);
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = weighted ^ inside_count.wrapping_mul(1_000_003);
    println!("{}", elapsed_ns);
    println!("{}", check);
}
