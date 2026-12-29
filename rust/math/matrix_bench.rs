/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/MatrixBench.vex (1,000,000 mat4*vec4).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn run_matrix(count: u32) -> i64 {
    let (m00, m01, m02, m03) = (0.866f64, -0.5f64, 0.1f64, 1.25f64);
    let (m10, m11, m12, m13) = (0.5f64, 0.866f64, -0.2f64, -0.75f64);
    let (m20, m21, m22, m23) = (-0.1f64, 0.2f64, 0.95f64, 0.5f64);
    let (m30, m31, m32, m33) = (0.0f64, 0.0f64, 0.0f64, 1.0f64);

    let mut sum_x: f64 = 0.0;
    let mut sum_y: f64 = 0.0;
    let mut sum_z: f64 = 0.0;
    for i in 0..count {
        let vx = ((i & 255) as f64) * 0.01f64;
        let vy = (((i * 3) & 255) as f64) * 0.01f64;
        let vz = (((i * 7) & 255) as f64) * 0.01f64;
        let vw = 1.0f64;
        let rx = m00 * vx + m01 * vy + m02 * vz + m03 * vw;
        let ry = m10 * vx + m11 * vy + m12 * vz + m13 * vw;
        let rz = m20 * vx + m21 * vy + m22 * vz + m23 * vw;
        let rw = m30 * vx + m31 * vy + m32 * vz + m33 * vw;
        sum_x += rx;
        sum_y += ry;
        sum_z += rz + rw;
    }
    ((sum_x * 10.0) as i64) + ((sum_y * 10.0) as i64) + ((sum_z * 10.0) as i64)
}

fn main() {
    let count = black_box(1_000_000u32);
    let t0 = Instant::now();
    let check = run_matrix(count);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}
