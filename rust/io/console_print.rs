/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/io/ConsolePrintBench.vex (1,000,000 prints).
 */

use std::io::{self, Write};
use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    for _ in 0..1_000_000u32 {
        print!("x");
    }
    let _ = io::stdout().flush();
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("\n{}\n1000000", elapsed_ns);
}
