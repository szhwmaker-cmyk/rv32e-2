# SPI Flash 启动说明

本文档说明RV32E SoC从SPI Flash启动程序的方法和流程。

## 启动方式

RV32E SoC支持两种启动方式：

### 方式1：直接从RAM运行（当前默认方式）

**适用场景**：仿真测试、FPGA调试

**工作流程**：
1. 处理器复位时PC初始化为0x1000_0000（Flash基地址）
2. 外部工具（如JTAG调试器）将程序加载到RAM（0x8000_0000）
3. 手动设置PC跳转到RAM开始执行

**链接脚本配置**：
```ld
MEMORY {
    FLASH (rx)  : ORIGIN = 0x10000000, LENGTH = 16M
    RAM   (rwx) : ORIGIN = 0x80000000, LENGTH = 256K
}

SECTIONS {
    .text : { *(.text*) } > RAM  /* 代码段在RAM */
    .data : { *(.data*) } > RAM  /* 数据段在RAM */
}
```

**优点**：
- 调试方便
- 执行速度快（RAM访问比Flash快）
- 可随时修改程序

**缺点**：
- 需要外部加载工具
- 掉电后程序丢失

---

### 方式2：从SPI Flash启动（需要添加Bootloader）

**适用场景**：实际应用、独立运行

**工作流程**：
1. 处理器复位，PC=0x1000_0000（Flash基地址）
2. 执行Flash中的Bootloader代码
3. Bootloader将应用程序从Flash复制到RAM
4. 跳转到RAM执行应用程序

**需要的组件**：

#### 2.1 Bootloader程序

创建`software/bootloader/bootloader.c`：

```c
#include <stdint.h>

#define FLASH_BASE  0x10000000
#define RAM_BASE    0x80000000
#define APP_SIZE    (64 * 1024)  // 应用程序大小

void bootloader_main(void) {
    volatile uint32_t *src = (uint32_t *)(FLASH_BASE + 0x1000);  // Flash中应用程序偏移
    volatile uint32_t *dst = (uint32_t *)RAM_BASE;
    uint32_t words = APP_SIZE / 4;

    // 复制应用程序到RAM
    for (uint32_t i = 0; i < words; i++) {
        dst[i] = src[i];
    }

    // 跳转到应用程序
    void (*app_entry)(void) = (void (*)(void))RAM_BASE;
    app_entry();
}
```

#### 2.2 Bootloader链接脚本

创建`software/bootloader/bootloader.ld`：

```ld
MEMORY {
    FLASH (rx) : ORIGIN = 0x10000000, LENGTH = 4K   /* Bootloader在Flash开头 */
    RAM (rwx)  : ORIGIN = 0x80000000, LENGTH = 256K
}

SECTIONS {
    .text : {
        *(.text.init)
        *(.text*)
    } > FLASH  /* Bootloader代码在Flash */

    .stack : {
        . = ALIGN(16);
        __stack_bottom = .;
        . = . + 0x400;  /* 1KB stack for bootloader */
        __stack_top = .;
    } > RAM
}
```

#### 2.3 应用程序链接脚本修改

修改`software/common/link.ld`中的Flash起始地址：

```ld
MEMORY {
    FLASH (rx)  : ORIGIN = 0x10001000, LENGTH = 15M  /* 从Flash 4KB后开始 */
    RAM   (rwx) : ORIGIN = 0x80000000, LENGTH = 256K
}

SECTIONS {
    /* 应用程序先链接到Flash地址，运行时由Bootloader复制到RAM */
    .text : AT(0x10001000) {
        *(.text*)
    } > RAM

    .data : AT(0x10001000 + SIZEOF(.text)) {
        *(.data*)
    } > RAM
}
```

#### 2.4 Flash映像生成

创建`software/scripts/make_flash_image.sh`：

```bash
#!/bin/bash
# 生成完整的Flash映像

# 构建Bootloader
cd software/bootloader
make clean && make

# 构建应用程序
cd ../app
make clean && make

# 合并到Flash映像
cd ..
# Bootloader在偏移0
dd if=bootloader/bootloader.bin of=flash_image.bin bs=4096 count=1
# 应用程序在偏移4KB
dd if=app/hello.bin of=flash_image.bin bs=4096 seek=1

echo "Flash image generated: flash_image.bin"
hexdump -C flash_image.bin | head -20
```

---

## Flash映像烧录

### 使用FPGA工具烧录

```bash
# 对于Vivado
write_cfgmem -format bin -interface spix4 \
  -size 16 -loadbit "up 0x0 design.bit" \
  -loaddata "up 0x0 flash_image.bin" \
  -file spi_flash.bin

# 烧录到Flash
program_flash -f spi_flash.bin -offset 0x0 -flash_type s25fl128sxxxxxx0
```

### 使用仿真测试

在仿真中，可以在testbench中初始化Flash模型：

```scala
// 在SoCTest中加载Flash映像
test(new RV32ESoC()) { dut =>
  // 加载Flash内容
  val flashData = os.read.bytes(os.pwd / "software" / "flash_image.bin")
  for ((byte, addr) <- flashData.zipWithIndex) {
    // 写入Flash模型
    dut.io.flash_spi.initMemory(addr, byte)
  }

  // 运行测试
  dut.clock.step(10000)

  // 验证UART输出
  // ...
}
```

---

## 方式3：XIP（Execute In Place）直接从Flash执行

**说明**：此方式不将程序复制到RAM，直接从Flash执行。

**优点**：
- 节省RAM空间
- 启动更快（无需复制）

**缺点**：
- 执行速度较慢（Flash访问慢于RAM）
- 不能修改代码段

**链接脚本配置**：

```ld
MEMORY {
    FLASH (rx)  : ORIGIN = 0x10000000, LENGTH = 16M
    RAM   (rwx) : ORIGIN = 0x80000000, LENGTH = 256K
}

SECTIONS {
    .text : {
        *(.text*)
    } > FLASH  /* 代码段在Flash，直接执行 */

    .rodata : {
        *(.rodata*)
    } > FLASH  /* 只读数据也在Flash */

    .data : AT(LOADADDR(.rodata) + SIZEOF(.rodata)) {
        __data_start = .;
        *(.data*)
        __data_end = .;
    } > RAM  /* 可写数据必须在RAM */

    .bss : {
        *(.bss*)
    } > RAM
}
```

**启动代码修改**（`start.S`）：

```assembly
_start:
    # 设置栈指针
    la sp, __stack_top

    # 复制.data段从Flash到RAM
    la a0, __data_start
    la a1, __data_end
    la a2, __data_load_start
copy_data:
    beq a0, a1, copy_data_done
    lw t0, 0(a2)
    sw t0, 0(a0)
    addi a0, a0, 4
    addi a2, a2, 4
    j copy_data
copy_data_done:

    # 清零BSS
    la a0, __bss_start
    la a1, __bss_end
clear_bss:
    beq a0, a1, clear_bss_done
    sw zero, 0(a0)
    addi a0, a0, 4
    j clear_bss
clear_bss_done:

    # 跳转到main
    call main

halt:
    j halt
```

---

## 当前实现状态

✅ **已实现**：
- SPI Flash控制器硬件
- 从RAM运行的软件框架
- 完整的编译和链接流程

⚠️ **待实现**（可选）：
- Bootloader程序
- Flash映像生成脚本
- XIP启动支持
- Flash烧录工具集成

---

## 推荐的启动方式

### 开发阶段
使用**方式1**（直接从RAM运行）：
- 快速迭代
- 调试方便
- 无需Flash编程

### 生产部署
使用**方式2**（Bootloader + Flash）：
- 可靠启动
- 支持固件更新
- 代码在RAM中运行速度快

### 低成本应用
使用**方式3**（XIP）：
- 节省RAM
- 简化启动流程
- 适合代码量大但RAM少的场景

---

## 示例：完整启动流程

### 步骤1：构建所有组件

```bash
# 构建硬件
mill rv32e.compile

# 构建软件
cd software
./scripts/make_flash_image.sh
```

### 步骤2：仿真测试

```bash
# 运行SoC测试（包含Flash启动）
mill rv32e.test.testOnly rv32e.soc.SoCTest
```

### 步骤3：FPGA部署

```bash
# 生成Verilog
mill rv32e.runMain circt.stage.ChiselMain --target-dir generated

# 综合和实现（Vivado）
vivado -mode batch -source scripts/build_fpga.tcl

# 烧录Flash
./scripts/program_flash.sh software/flash_image.bin
```

### 步骤4：验证启动

通过串口观察输出：

```
RV32E SoC Test Program
Hello World!
========================
Count: 1
Count: 2
...
```

---

## 常见问题

### Q1: Flash地址空间是多少？
A: 0x1000_0000 - 0x1FFF_FFFF（256MB，实际Flash大小可能更小）

### Q2: 为什么需要Bootloader？
A: 因为Flash执行速度慢，Bootloader将程序复制到RAM后执行更快。

### Q3: 可以省略Bootloader吗？
A: 可以，使用XIP方式直接从Flash执行，但速度较慢。

### Q4: 如何更新Flash中的程序？
A: 可以通过JTAG、SPI编程器，或者实现在线固件更新（OTA）功能。

### Q5: Flash映像最大可以多大？
A: 取决于Flash芯片容量，通常为几MB到几十MB。

---

## 参考资料

- SPI Flash控制器：`src/main/scala/rv32e/peripheral/SPIFlash.scala`
- SoC地址映射：`README.md` 第106-115行
- 链接脚本：`software/common/link.ld`
- 启动代码：`software/common/start.S`

---

**文档版本**: 1.0
**更新日期**: 2025-11-10
**作者**: RV32E SoC Project Team
