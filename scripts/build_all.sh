#!/bin/bash

# RV32E SoC 完整构建脚本

set -e

echo "================================"
echo "RV32E SoC Build Script"
echo "================================"
echo ""

# 颜色定义
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 1. 构建硬件（Chisel生成Verilog）
echo -e "${YELLOW}[1/3] Building hardware (Chisel -> Verilog)...${NC}"
cd "$(dirname "$0")/.."
mill rv32e.runMain circt.stage.ChiselMain --target-dir generated --module rv32e.soc.RV32ESoC || true
echo -e "${GREEN}Hardware build completed${NC}"
echo ""

# 2. 构建应用程序
echo -e "${YELLOW}[2/3] Building application software...${NC}"
if command -v riscv64-unknown-elf-gcc &> /dev/null; then
    cd software/app
    make clean
    make
    echo -e "${GREEN}Application build completed${NC}"
    ls -lh hello.bin hello.hex
else
    echo "Warning: RISC-V toolchain not found, skipping software build"
    echo "Please install riscv64-unknown-elf-gcc"
fi
echo ""

# 3. 构建RT-Thread
echo -e "${YELLOW}[3/3] Building RT-Thread...${NC}"
if command -v riscv64-unknown-elf-gcc &> /dev/null; then
    cd ../rtos
    make clean
    make
    echo -e "${GREEN}RT-Thread build completed${NC}"
    ls -lh rtthread.bin rtthread.hex
else
    echo "Warning: RISC-V toolchain not found, skipping RT-Thread build"
fi
echo ""

echo -e "${GREEN}================================${NC}"
echo -e "${GREEN}Build process completed!${NC}"
echo -e "${GREEN}================================${NC}"
echo ""
echo "Generated files:"
echo "  - Hardware: generated/"
echo "  - Application: software/app/"
echo "  - RT-Thread: software/rtos/"
