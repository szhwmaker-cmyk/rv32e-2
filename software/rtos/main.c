// RT-Thread 简化版主程序
#include <stdint.h>
#include "board.h"

// 外部函数声明
extern void rt_system_init(void);
extern void rt_system_scheduler_start(void);
extern void rt_thread_list(void);

// 测试任务1
void thread1_entry(void *param) {
    int count = 0;
    while (1) {
        uart_puts("[Thread1] Running... ");
        uart_putc('0' + (count % 10));
        uart_puts("\r\n");
        GPIO_DATA_OUT = 0xAAAAAAAA;
        delay(100000);
        count++;
    }
}

// 测试任务2
void thread2_entry(void *param) {
    int count = 0;
    while (1) {
        uart_puts("[Thread2] Running... ");
        uart_putc('0' + (count % 10));
        uart_puts("\r\n");
        GPIO_DATA_OUT = 0x55555555;
        delay(100000);
        count++;
    }
}

int main(void) {
    // 初始化硬件
    uart_init();
    gpio_init();

    uart_puts("\r\n");
    uart_puts("========================================\r\n");
    uart_puts("  RV32E SoC - RT-Thread Simple Demo\r\n");
    uart_puts("========================================\r\n");
    uart_puts("\r\n");

    // 初始化RT-Thread
    rt_system_init();

    // 注意：实际的任务创建需要栈空间和完整的上下文切换
    // 这里只是演示框架，完整实现需要更多代码

    uart_puts("[Main] RT-Thread initialization complete\r\n");
    uart_puts("[Main] This is a simplified version without full context switching\r\n");
    uart_puts("\r\n");

    // 显示任务列表
    rt_thread_list();

    // 模拟任务运行
    uart_puts("\r\n[Main] Starting task simulation...\r\n\r\n");

    int count = 0;
    while (1) {
        // 模拟任务1
        uart_puts("[Task1] LED Pattern A\r\n");
        GPIO_DATA_OUT = 0xAAAAAAAA;
        delay(200000);

        // 模拟任务2
        uart_puts("[Task2] LED Pattern B\r\n");
        GPIO_DATA_OUT = 0x55555555;
        delay(200000);

        count++;
        if (count >= 10) {
            uart_puts("\r\n[Main] Demo completed!\r\n");
            break;
        }
    }

    // 停止
    uart_puts("[Main] System halted\r\n");
    while (1);

    return 0;
}
