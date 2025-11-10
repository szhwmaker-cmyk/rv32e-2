#include "board.h"

// 初始化UART
void uart_init(void) {
    UART_CTRL = 0x03;  // 使能TX和RX
}

// UART发送字符
void uart_putc(char c) {
    // 等待TX不满
    while ((UART_STATUS & 0x01) != 0);
    UART_TXDATA = c;
}

// UART发送字符串
void uart_puts(const char* s) {
    while (*s) {
        uart_putc(*s++);
    }
}

// 初始化GPIO
void gpio_init(void) {
    GPIO_DIR = 0xFFFFFFFF;  // 全部设为输出
    GPIO_OE = 0xFFFFFFFF;   // 输出使能
}

// 简单延时
void delay(int count) {
    for (volatile int i = 0; i < count; i++);
}
