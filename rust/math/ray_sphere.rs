/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/RaySphereBench.vex (1,000,000 ray tests).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let cx: f64 = 0.0;
    let cy: f64 = 0.0;
    let cz: f64 = -5.0;
    let r2: f64 = 2.25;
    let mut dist_acc: f64 = 0.0;
    let mut hits: u64 = 0;

    for i in 0..1_000_000u32 {
        let dx = (((i & 1023) as f64) - 511.5) * 0.002;
        let dy = ((((i >> 10) & 1023) as f64) - 511.5) * 0.002;
        let dz = -1.0;
        let ox = 0.0 - cx;
        let oy = 0.0 - cy;
        let oz = 0.0 - cz;
        let a = dx * dx + dy * dy + dz * dz;
        let b = ox * dx + oy * dy + oz * dz;
        let c = ox * ox + oy * oy + oz * oz - r2;
        let disc = b * b - a * c;
        if disc >= 0.0 {
            let t = (-b - disc.sqrt()) / a;
            if t > 0.0 {
                dist_acc += t;
                hits += 1;
            }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (dist_acc * 100.0) as i64 + hits as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
