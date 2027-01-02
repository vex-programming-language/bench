/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/vex/buffer/StreamPipelineBench.vex.
 */

use std::fs::{self, File};
use std::io::{Read, Write};
use std::time::Instant;

fn transform_chunk(chunk: &mut [u8], chunk_key: u32) -> u64 {
    let mut acc: u64 = 0;
    let mask = chunk_key & 255;
    for b in chunk.iter_mut() {
        let v = (((*b as u32) ^ mask) + 17) & 255;
        *b = v as u8;
        acc = acc.wrapping_mul(31).wrapping_add(v as u64);
    }
    acc
}

fn main() {
    let in_path = "/tmp/vex_bench_pipe_in_rust.bin";
    let out_path = "/tmp/vex_bench_pipe_out_rust.bin";
    let chunk_size: usize = 65536;
    let chunks_per_round: usize = 64;
    let mut chunk = vec![0u8; chunk_size];

    let mut ok = true;
    match File::create(in_path) {
        Ok(mut wf) => {
            for c in 0..chunks_per_round {
                for i in 0..chunk_size {
                    chunk[i] = (((i * 19 + c * 7 + 3) ^ (i >> 4)) & 255) as u8;
                }
                if wf.write_all(&chunk).is_err() {
                    ok = false;
                    break;
                }
            }
        }
        Err(_) => ok = false,
    }

    let t0 = Instant::now();
    let mut total_acc: u64 = 0;
    let mut total_bytes: u64 = 0;
    if ok {
        for round in 0..4u32 {
            let rf_res = File::open(in_path);
            let wf_res = File::create(out_path);
            match (rf_res, wf_res) {
                (Ok(mut rf), Ok(mut wf)) => {
                    let mut c_idx: u32 = 0;
                    loop {
                        match rf.read(&mut chunk) {
                            Ok(0) => break,
                            Ok(got) => {
                                total_acc ^= transform_chunk(&mut chunk[..got], c_idx + round * 13);
                                if wf.write_all(&chunk[..got]).is_err() {
                                    ok = false;
                                    break;
                                }
                                total_bytes += got as u64;
                                c_idx += 1;
                            }
                            Err(_) => {
                                ok = false;
                                break;
                            }
                        }
                    }
                }
                _ => ok = false,
            }
            if !ok {
                break;
            }
        }
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let _ = fs::remove_file(in_path);
    let _ = fs::remove_file(out_path);

    let check = total_acc ^ total_bytes;
    println!("{}", elapsed_ns);
    println!("{}", check);
    if !ok || total_bytes != 16_777_216 {
        std::process::exit(1);
    }
}
