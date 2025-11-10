#!/bin/bash

# RV32E SoC 测试脚本

set -e

echo "================================"
echo "RV32E SoC Test Script"
echo "================================"
echo ""

cd "$(dirname "$0")/.."

# 颜色定义
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# 运行所有测试
echo -e "${YELLOW}Running all tests...${NC}"
echo ""

# 运行单元测试
echo -e "${YELLOW}[1] Running ALU tests...${NC}"
mill rv32e.test.testOnly rv32e.core.ALUTest

echo -e "${YELLOW}[2] Running RegFile tests...${NC}"
mill rv32e.test.testOnly rv32e.core.RegFileTest

echo -e "${YELLOW}[3] Running UART tests...${NC}"
mill rv32e.test.testOnly rv32e.peripheral.UARTTest

echo -e "${YELLOW}[4] Running GPIO tests...${NC}"
mill rv32e.test.testOnly rv32e.peripheral.GPIOTest

echo -e "${YELLOW}[5] Running SPI Master tests...${NC}"
mill rv32e.test.testOnly rv32e.peripheral.SPIMasterTest

echo -e "${YELLOW}[6] Running I2C Master tests...${NC}"
mill rv32e.test.testOnly rv32e.peripheral.I2CMasterTest

echo -e "${YELLOW}[7] Running SPI Flash tests...${NC}"
mill rv32e.test.testOnly rv32e.peripheral.SPIFlashTest

echo ""
echo -e "${GREEN}================================${NC}"
echo -e "${GREEN}All tests completed!${NC}"
echo -e "${GREEN}================================${NC}"
