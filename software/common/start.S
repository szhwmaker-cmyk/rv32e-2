# RV32E SoC 启动代码

.section .text.init
.global _start

_start:
    # 设置栈指针
    la sp, __stack_top

    # 清零BSS段
    la a0, __bss_start
    la a1, __bss_end
clear_bss:
    beq a0, a1, clear_bss_done
    sw zero, 0(a0)
    addi a0, a0, 4
    j clear_bss
clear_bss_done:

    # 跳转到main函数
    call main

    # 如果main返回，进入死循环
halt:
    j halt
