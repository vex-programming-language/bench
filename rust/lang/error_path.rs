/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/lang/ErrorPathBench.vex (1M checked calls).
 */

use std::time::Instant;

#[inline(never)]
fn checked_div(x: u64, d: u64) -> Result<u64, ()> {
    if d == 0 {
        return Err(());
    }
    Ok((x * 7 + 3) / d)
}

fn main() {
    let t0 = Instant::now();
    let mut ok_sum: u64 = 0;
    let mut err_count: u64 = 0;
    for i in 0..1_000_000u32 {
        let d = if i % 10 == 0 { 0 } else { ((i & 31) + 1) as u64 };
        match checked_div(i as u64, d) {
            Ok(v) => ok_sum = ok_sum.wrapping_add(v),
            Err(()) => err_count += 1,
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = ok_sum ^ err_count.wrapping_mul(1_000_003);
    println!("{}", elapsed_ns);
    println!("{}", check);
}
