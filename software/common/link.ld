/* RV32E SoC 链接脚本 */

OUTPUT_ARCH("riscv")
ENTRY(_start)

MEMORY {
    FLASH (rx)  : ORIGIN = 0x10000000, LENGTH = 16M
    RAM   (rwx) : ORIGIN = 0x80000000, LENGTH = 256K
}

SECTIONS {
    /* 代码段 - 放在RAM中（从Flash加载） */
    .text : {
        *(.text.init)
        *(.text*)
        . = ALIGN(4);
    } > RAM

    /* 只读数据段 */
    .rodata : {
        *(.rodata*)
        . = ALIGN(4);
    } > RAM

    /* 数据段 */
    .data : {
        *(.data*)
        . = ALIGN(4);
    } > RAM

    /* BSS段 */
    .bss : {
        __bss_start = .;
        *(.bss*)
        *(COMMON)
        . = ALIGN(4);
        __bss_end = .;
    } > RAM

    /* 栈 */
    .stack : {
        . = ALIGN(16);
        __stack_bottom = .;
        . = . + 0x2000;  /* 8KB stack */
        __stack_top = .;
    } > RAM

    /* 丢弃不需要的段 */
    /DISCARD/ : {
        *(.eh_frame*)
    }
}
