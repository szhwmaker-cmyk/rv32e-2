#ifndef __BOARD_H__
#define __BOARD_H__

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

// 函数声明
void uart_init(void);
void uart_putc(char c);
void uart_puts(const char* s);
void gpio_init(void);
void delay(int count);

#endif // __BOARD_H__
