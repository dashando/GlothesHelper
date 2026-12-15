#!/usr/bin/env bash
set -euo pipefail
project_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
llvm_directory="$project_directory/.toolchains/llvm-21-aarch64-macos-dev-97"
archive_path="$project_directory/.toolchains/llvm-dev.tar.gz"
if [[ ! -f "$llvm_directory/lib/libclang.dylib" ]]; then
    mkdir -p "$project_directory/.toolchains"
    curl --fail --location --retry 3 "https://download.jetbrains.com/kotlin/native/resources/llvm/21-aarch64-macos/llvm-21-aarch64-macos-dev-97.tar.gz" --output "$archive_path"
    tar -xzf "$archive_path" -C "$project_directory/.toolchains"
    rm "$archive_path"
fi
printf '%s\n' "$llvm_directory"
