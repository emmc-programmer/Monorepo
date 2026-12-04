// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: GPL-3.0-or-later

// Address map of top_soc_simple (see top_soc_simple/src/top_soc_simple.scala)
#pragma once

#include <stdint.h>

#define CPU_FREQ      50000000

#define REG32(addr)   (*(volatile uint32_t *)(addr))

// UART
#define UART_BASE     0x10001000
#define UART_DATA     REG32(UART_BASE + 0x00)  // write: send byte, read: bit 16 = valid, bits 7..0 = byte
#define UART_STATUS   REG32(UART_BASE + 0x04)  // bits 23..16 = free space in tx fifo, bits 31..24 = rx fifo occupancy

// Board IO
#define BOARD_BASE    0x10002000
#define LEDR          REG32(BOARD_BASE + 0x00)
#define LEDG          REG32(BOARD_BASE + 0x04)
#define SW            REG32(BOARD_BASE + 0x08)
#define KEY           REG32(BOARD_BASE + 0x0C)

// CLINT timer, mtime counts with CPU_FREQ
#define CLINT_BASE    0x10010000
#define MTIME_LO      REG32(CLINT_BASE + 0xBFF8)
#define MTIME_HI      REG32(CLINT_BASE + 0xBFFC)
