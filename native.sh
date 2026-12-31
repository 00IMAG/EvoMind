#!/bin/bash
set -eu
mkdir -p out/lib/arm64-v8a
rustc model.rs --target aarch64-linux-android --crate-type cdylib -C linker=rust-lld -C linker-flavor=ld.lld -C panic=abort -C opt-level=3 -C link-arg=-z -C link-arg=max-page-size=16384 -C link-arg=-soname -C link-arg=libseed.so -C strip=symbols -o out/lib/arm64-v8a/libseed.so
