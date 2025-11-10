// 简化的RT-Thread实现（无中断，无系统指令）
// 适用于RV32E SoC

#include <stdint.h>
#include <stddef.h>  // 定义NULL
#include "board.h"

// 任务控制块
typedef struct rt_thread {
    void *sp;              // 栈指针
    uint32_t state;        // 任务状态
    uint32_t priority;     // 优先级
    char name[16];         // 任务名称
    struct rt_thread *next; // 链表指针
} rt_thread_t;

// 任务状态
#define RT_THREAD_READY   0
#define RT_THREAD_SUSPEND 1
#define RT_THREAD_CLOSE   2

// 全局变量
static rt_thread_t *current_thread = NULL;
static rt_thread_t *thread_list = NULL;

// 初始化RT-Thread
void rt_system_init(void) {
    uart_puts("[RT-Thread] System initializing...\r\n");
    current_thread = NULL;
    thread_list = NULL;
}

// 创建任务（简化版）
void rt_thread_create(rt_thread_t *thread, const char *name,
                      void (*entry)(void *), void *param,
                      void *stack, uint32_t stack_size,
                      uint32_t priority) {
    // 设置任务名称
    for (int i = 0; i < 15 && name[i]; i++) {
        thread->name[i] = name[i];
        thread->name[i + 1] = '\0';
    }

    // 初始化栈
    thread->sp = (void *)((uint32_t)stack + stack_size);
    thread->state = RT_THREAD_READY;
    thread->priority = priority;
    thread->next = NULL;

    // 添加到任务列表
    if (thread_list == NULL) {
        thread_list = thread;
    } else {
        rt_thread_t *p = thread_list;
        while (p->next != NULL) {
            p = p->next;
        }
        p->next = thread;
    }

    uart_puts("[RT-Thread] Thread created: ");
    uart_puts(thread->name);
    uart_puts("\r\n");
}

// 简单的任务调度器（无中断版本）
void rt_schedule(void) {
    if (thread_list == NULL) return;

    // 选择下一个就绪任务
    rt_thread_t *next = thread_list;
    while (next && next->state != RT_THREAD_READY) {
        next = next->next;
    }

    if (next && next != current_thread) {
        current_thread = next;
    }
}

// 任务延时（简单实现）
void rt_thread_delay(uint32_t ticks) {
    for (volatile uint32_t i = 0; i < ticks * 1000; i++);
    rt_schedule();
}

// 启动调度器
void rt_system_scheduler_start(void) {
    uart_puts("[RT-Thread] Scheduler started\r\n");

    // 简单的轮询调度
    while (1) {
        rt_thread_t *thread = thread_list;
        while (thread) {
            if (thread->state == RT_THREAD_READY) {
                current_thread = thread;
                uart_puts("[RT-Thread] Running: ");
                uart_puts(thread->name);
                uart_puts("\r\n");

                // 这里应该切换到任务的上下文
                // 由于是简化版本，我们只是模拟任务运行
                rt_thread_delay(100);
            }
            thread = thread->next;
        }
    }
}

// 打印任务信息
void rt_thread_list(void) {
    uart_puts("\r\n=== Thread List ===\r\n");
    rt_thread_t *thread = thread_list;
    int count = 0;
    while (thread) {
        count++;
        uart_puts("  ");
        uart_puts(thread->name);
        uart_puts(" - Priority: ");
        // 输出优先级（简单转换）
        uart_putc('0' + thread->priority);
        uart_puts("\r\n");
        thread = thread->next;
    }
    uart_puts("Total: ");
    uart_putc('0' + count);
    uart_puts(" threads\r\n");
}
