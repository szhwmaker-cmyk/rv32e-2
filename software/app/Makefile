# RV32E SoC 应用程序 Makefile

# RISC-V工具链前缀
CROSS_COMPILE ?= riscv64-unknown-elf-
CC = $(CROSS_COMPILE)gcc
OBJCOPY = $(CROSS_COMPILE)objcopy
OBJDUMP = $(CROSS_COMPILE)objdump
SIZE = $(CROSS_COMPILE)size

# 编译选项
ARCH = rv32e
ABI = ilp32e
CFLAGS = -march=$(ARCH) -mabi=$(ABI) -O2 -g -Wall -Wextra
CFLAGS += -nostdlib -nostartfiles -ffreestanding
CFLAGS += -I../common

LDFLAGS = -march=$(ARCH) -mabi=$(ABI) -nostdlib -nostartfiles
LDFLAGS += -T../common/link.ld

# 源文件
APP_SRCS = hello.c
COMMON_SRCS = ../common/start.S

# 目标文件
APP_OBJS = $(APP_SRCS:.c=.o)
COMMON_OBJS = $(COMMON_SRCS:.S=.o)
ALL_OBJS = $(APP_OBJS) $(COMMON_OBJS)

# 输出文件
TARGET = hello
ELF = $(TARGET).elf
BIN = $(TARGET).bin
HEX = $(TARGET).hex
LST = $(TARGET).lst

# 默认目标
all: $(BIN) $(HEX) $(LST)

# 生成ELF
$(ELF): $(ALL_OBJS)
	$(CC) $(LDFLAGS) -o $@ $^ -lgcc
	$(SIZE) $@

# 生成BIN
$(BIN): $(ELF)
	$(OBJCOPY) -O binary $< $@

# 生成HEX
$(HEX): $(ELF)
	$(OBJCOPY) -O verilog $< $@

# 生成反汇编
$(LST): $(ELF)
	$(OBJDUMP) -d $< > $@

# 编译C文件
%.o: %.c
	$(CC) $(CFLAGS) -c -o $@ $<

# 编译汇编文件
%.o: %.S
	$(CC) $(CFLAGS) -c -o $@ $<

# 清理
clean:
	rm -f $(ALL_OBJS) $(ELF) $(BIN) $(HEX) $(LST)
	rm -f ../common/*.o

.PHONY: all clean
