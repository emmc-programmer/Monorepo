// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: GPL-3.0-or-later

#include "soc.h"

// The simulation build (-DSIM) uses a short blink period
#ifdef SIM
#define BLINK_US 20
#else
#define BLINK_US 500000
#endif

static void uart_putc(char c)
{
  while (((UART_STATUS >> 16) & 0xFF) == 0)
    ;
  UART_DATA = c;
}

static void uart_puts(const char *s)
{
  while (*s)
    uart_putc(*s++);
}

static void delay_us(uint32_t us)
{
  uint32_t start = MTIME_LO;
  uint32_t ticks = us * (CPU_FREQ / 1000000);
  while (MTIME_LO - start < ticks)
    ;
}

int main(void)
{
  uint32_t count = 0;

  uart_puts("Hello from VexiiRiscv!\r\n");

  while (1) {
    LEDG = count & 1;  // blink LEDG[0]
    LEDR = SW;         // switches to red leds
    delay_us(BLINK_US);
    count++;
  }
}
