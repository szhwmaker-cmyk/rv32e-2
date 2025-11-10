// RV32E SoC 测试程序 - Hello World
// 编译命令见 Makefile

#include <stdint.h>

// 硬件地址定义
#define UART_BASE   0x20000000
#define GPIO_BASE   0x20010000

#define UART_TXDATA (*(volatile uint32_t*)(UART_BASE + 0x00))
#define UART_RXDATA (*(volatile uint32_t*)(UART_BASE + 0x04))
#define UART_STATUS (*(volatile uint32_t*)(UART_BASE + 0x08))
#define UART_CTRL   (*(volatile uint32_t*)(UART_BASE + 0x10))

#define GPIO_DATA_OUT (*(volatile uint32_t*)(GPIO_BASE + 0x04))
#define GPIO_DIR      (*(volatile uint32_t*)(GPIO_BASE + 0x08))
#define GPIO_OE       (*(volatile uint32_t*)(GPIO_BASE + 0x0C))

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

// 简单延时
void delay(int count) {
    for (volatile int i = 0; i < count; i++);
}

// 初始化UART
void uart_init() {
    UART_CTRL = 0x03;  // 使能TX和RX
}

// 初始化GPIO
void gpio_init() {
    GPIO_DIR = 0xFFFFFFFF;  // 全部设为输出
    GPIO_OE = 0xFFFFFFFF;   // 输出使能
}

// 主函数
int main() {
    uart_init();
    gpio_init();

    uart_puts("RV32E SoC Test Program\r\n");
    uart_puts("Hello World!\r\n");
    uart_puts("========================\r\n");

    int count = 0;
    while (1) {
        // LED闪烁
        GPIO_DATA_OUT = 0xAAAAAAAA;
        delay(100000);
        GPIO_DATA_OUT = 0x55555555;
        delay(100000);

        // 输出计数
        count++;
        uart_puts("Count: ");

        // 简单的整数转字符串
        char buf[16];
        int i = 0;
        int n = count;
        do {
            buf[i++] = '0' + (n % 10);
            n /= 10;
        } while (n > 0);

        // 反向输出
        for (int j = i - 1; j >= 0; j--) {
            uart_putc(buf[j]);
        }
        uart_puts("\r\n");

        if (count >= 10) break;
    }

    uart_puts("Test completed!\r\n");

    // 停止
    while (1);
    return 0;
}
