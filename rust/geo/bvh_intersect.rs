/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/geo/BvhIntersectBench.vex (1M rays BVH).
 */

use std::time::Instant;

fn main() {
    let rays: u32 = 1_000_000;
    let mut min_x = [0.0f64; 63];
    let mut max_x = [0.0f64; 63];
    let mut min_y = [0.0f64; 63];
    let mut max_y = [0.0f64; 63];
    let mut min_z = [0.0f64; 63];
    let mut max_z = [0.0f64; 63];
    let mut stack = [0usize; 32];

    for leaf in 0..32usize {
        let idx = 31 + leaf;
        let lx = ((leaf & 7) as f64) * 2.0 - 8.0;
        let ly = ((leaf >> 3) as f64) * 2.0 - 4.0;
        min_x[idx] = lx; max_x[idx] = lx + 1.5;
        min_y[idx] = ly; max_y[idx] = ly + 1.5;
        min_z[idx] = 2.0; max_z[idx] = 4.0;
    }
    for p in (0..31).rev() {
        let l = p * 2 + 1;
        let r = l + 1;
        min_x[p] = min_x[l].min(min_x[r]);
        max_x[p] = max_x[l].max(max_x[r]);
        min_y[p] = min_y[l].min(min_y[r]);
        max_y[p] = max_y[l].max(max_y[r]);
        min_z[p] = min_z[l].min(min_z[r]);
        max_z[p] = max_z[l].max(max_z[r]);
    }

    let t0 = Instant::now();
    let mut hits: u64 = 0;
    let mut leaf_sum: u64 = 0;
    for r in 0..rays {
        let ox = (((r & 63) as i32) - 32) as f64 * 0.25;
        let oy = ((((r >> 6) & 31) as i32) - 16) as f64 * 0.25;
        let inv_dx = if (r & 1) == 0 { 4.0 } else { -4.0 };
        let inv_dy = if (r & 2) == 0 { 4.0 } else { -4.0 };

        let mut sp = 1usize;
        stack[0] = 0;
        while sp > 0 {
            sp -= 1;
            let idx = stack[sp];
            let tx1 = (min_x[idx] - ox) * inv_dx;
            let tx2 = (max_x[idx] - ox) * inv_dx;
            let mut tmin = if tx1 < tx2 { tx1 } else { tx2 };
            let mut tmax = if tx1 > tx2 { tx1 } else { tx2 };

            let ty1 = (min_y[idx] - oy) * inv_dy;
            let ty2 = (max_y[idx] - oy) * inv_dy;
            let tymin = if ty1 < ty2 { ty1 } else { ty2 };
            let tymax = if ty1 > ty2 { ty1 } else { ty2 };
            if tymin > tmin { tmin = tymin; }
            if tymax < tmax { tmax = tymax; }

            let tz1 = min_z[idx];
            let tz2 = max_z[idx];
            if tz1 > tmin { tmin = tz1; }
            if tz2 < tmax { tmax = tz2; }

            if tmax >= tmin && tmax >= 0.0 {
                if idx >= 31 {
                    hits += 1;
                    leaf_sum = leaf_sum.wrapping_add((idx - 31) as u64);
                } else {
                    stack[sp] = idx * 2 + 1;
                    sp += 1;
                    stack[sp] = idx * 2 + 2;
                    sp += 1;
                }
            }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = leaf_sum ^ hits.wrapping_mul(1_000_003);
    println!("{}", elapsed_ns);
    println!("{}", check);
}
