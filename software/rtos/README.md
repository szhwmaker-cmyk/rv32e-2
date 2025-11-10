# RT-Thread 移植说明

本目录包含RT-Thread RTOS的简化移植，用于RV32E SoC。

## 特性

- 不需要中断支持
- 不需要系统指令支持
- 简化的任务调度
- 基础的内存管理

## 目录结构

```
rtos/
├── README.md           # 本文件
├── rtconfig.h          # RT-Thread配置
├── board.c             # 板级支持包
├── board.h             # 板级定义
├── rtthread_simple.c   # 简化的RT-Thread实现
└── main.c              # 主程序
```

## 编译

```bash
cd software/rtos
make
```

## 生成文件

- `rtthread.elf` - ELF可执行文件
- `rtthread.bin` - 二进制文件（用于烧录到Flash）
- `rtthread.hex` - HEX文件（用于仿真）

## 使用说明

1. 将生成的bin文件烧录到SPI Flash
2. 复位SoC，处理器将从Flash加载并执行程序
3. 通过UART输出可以查看运行状态

## 注意事项

由于RV32E的限制（16个寄存器），某些RT-Thread功能可能需要调整或禁用。
本实现为简化版本，仅包含最基本的功能。
