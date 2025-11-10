# RV32E SoC - RISC-V 五级流水线处理器系统

本项目实现了一个完整的基于 RISC-V RV32E 指令集的五级流水线处理器 SoC 系统。

## 项目特性

### 处理器核心
- **架构**: RV32E 五级流水线 (IF → ID → EX → MEM → WB)
- **指令集**: RV32E 基础整数指令集（16个通用寄存器）
- **冒险处理**:
  - 数据转发（Data Forwarding）
  - Load-Use 冒险检测
  - 分支预测（静态预测）
- **性能**: 理想 CPI 1.0，实际约 1.3-1.5

### 存储系统
- **SRAM**: 256KB 片上存储器
- **SPI Flash**: 支持 XIP 或 Boot Loader 模式启动

### 外设系统
- **UART**: 可配置波特率，默认 115200 bps
- **GPIO**: 32位通用 I/O
- **SPI Master**: 支持多个片选
- **I2C Master**: 标准模式和快速模式
- **SPI Flash控制器**: 支持 Fast Read 命令

### 总线架构
- **协议**: Wishbone B4 Pipeline
- **拓扑**: 单主多从，共享总线
- **地址空间**: 32位地址空间，统一编址

## 目录结构

```
rv32e-2/
├── build.sc                    # Mill 构建配置
├── src/
│   ├── main/scala/rv32e/
│   │   ├── common/             # 公共定义（总线、配置）
│   │   ├── core/               # 处理器核心
│   │   ├── peripheral/         # 外设控制器
│   │   └── soc/                # SoC 集成
│   └── test/scala/rv32e/       # 测试用例
├── software/
│   ├── app/                    # 应用程序示例
│   ├── rtos/                   # RT-Thread 移植
│   └── common/                 # 公共代码（启动、链接脚本）
├── scripts/                    # 构建和测试脚本
└── README.md                   # 本文件
```

## 环境要求

### 硬件设计
- Java 11+
- Mill 0.11+
- Chisel 6.5

### 软件开发
- RISC-V GNU Toolchain (riscv64-unknown-elf-gcc)
  - 支持 RV32E 架构
  - 支持 ilp32e ABI

## 快速开始

### 1. 构建硬件

```bash
# 编译 Chisel 代码
mill rv32e.compile

# 运行测试
./scripts/run_tests.sh

# 生成 Verilog
mill rv32e.runMain circt.stage.ChiselMain \
  --target-dir generated \
  --module rv32e.soc.RV32ESoC
```

### 2. 构建软件

```bash
# 构建应用程序
cd software/app
make

# 构建 RT-Thread
cd ../rtos
make

# 或使用自动化脚本
./scripts/build_all.sh
```

### 3. 运行测试

```bash
# 运行单元测试
mill rv32e.test

# 运行特定测试
mill rv32e.test.testOnly rv32e.core.ALUTest
```

## 地址映射

| 设备 | 基地址 | 大小 | 描述 |
|------|--------|------|------|
| SPI Flash | 0x1000_0000 | 256 MB | Flash 存储空间 |
| UART | 0x2000_0000 | 64 KB | UART 控制器 |
| GPIO | 0x2001_0000 | 64 KB | GPIO 控制器 |
| SPI Master | 0x2002_0000 | 64 KB | SPI 主控制器 |
| I2C Master | 0x2003_0000 | 64 KB | I2C 主控制器 |
| RAM | 0x8000_0000 | 256 KB | SRAM |

## 寄存器映射

### UART (Base: 0x2000_0000)
| 偏移 | 名称 | 描述 |
|------|------|------|
| 0x00 | TXDATA | 发送数据寄存器 |
| 0x04 | RXDATA | 接收数据寄存器 |
| 0x08 | STATUS | 状态寄存器 |
| 0x0C | BAUD | 波特率分频值 |
| 0x10 | CTRL | 控制寄存器 |

### GPIO (Base: 0x2001_0000)
| 偏移 | 名称 | 描述 |
|------|------|------|
| 0x00 | DATA_IN | 输入数据 |
| 0x04 | DATA_OUT | 输出数据 |
| 0x08 | DIR | 方向控制 |
| 0x0C | OE | 输出使能 |

## 软件示例

### Hello World 程序

```c
#include <stdint.h>

#define UART_TXDATA (*(volatile uint32_t*)0x20000000)
#define GPIO_DATA_OUT (*(volatile uint32_t*)0x20010004)

void uart_putc(char c) {
    UART_TXDATA = c;
}

int main() {
    uart_putc('H');
    uart_putc('i');
    GPIO_DATA_OUT = 0xAAAAAAAA;  // LED 控制
    while(1);
    return 0;
}
```

### 编译命令

```bash
riscv64-unknown-elf-gcc -march=rv32e -mabi=ilp32e \
  -O2 -nostdlib -T link.ld \
  start.S hello.c -o hello.elf

riscv64-unknown-elf-objcopy -O binary hello.elf hello.bin
```

## 启动流程

1. **复位**: PC 初始化为 0x1000_0000 (Flash 基地址)
2. **Boot Loader**: 从 Flash 加载程序到 RAM
3. **跳转**: 跳转到 RAM 地址 0x8000_0000 执行
4. **应用程序**: 用户程序开始运行

## 性能指标

| 指标 | 值 |
|------|------|
| 最大频率 | 50 MHz (FPGA) |
| 理想 CPI | 1.0 |
| 实际 CPI | 1.3 - 1.5 |
| Load-Use 惩罚 | 1 周期 |
| 分支跳转惩罚 | 2 周期 |
| SRAM 延迟 | 1 周期 |

## 测试覆盖

- ✅ ALU 所有操作
- ✅ 寄存器文件读写
- ✅ UART 收发
- ✅ GPIO 输入输出
- ✅ SPI Master 传输
- ✅ I2C Master 通信
- ✅ SPI Flash 读取
- ✅ SoC 集成

## 已知限制

1. **RV32E**: 仅支持 16 个寄存器 (x0-x15)
2. **无中断**: 当前版本不支持中断处理
3. **简化外设**: 外设实现为简化版本，适用于基本功能
4. **无缓存**: 没有指令或数据缓存
5. **单发射**: 每周期最多执行一条指令

## 未来改进

- [ ] 实现中断和异常处理
- [ ] 添加指令和数据缓存
- [ ] 支持 M 扩展（乘除法）
- [ ] 动态分支预测
- [ ] 多周期乘除法器
- [ ] DMA 控制器
- [ ] 更完整的外设支持

## 参考文档

- [RISC-V Specifications](https://riscv.org/specifications/)
- [Wishbone B4 Specification](https://opencores.org/howto/wishbone)
- [Chisel Documentation](https://www.chisel-lang.org/)

## 许可证

本项目基于教育和研究目的开发。

## 作者

RV32E SoC Project Team

## 更新日志

### v1.0 (2025-11-10)
- 完整的五级流水线处理器核心
- Wishbone 总线互联
- UART, GPIO, SPI, I2C 外设
- SPI Flash 控制器
- 应用程序和 RT-Thread 示例
- 完整的测试套件
