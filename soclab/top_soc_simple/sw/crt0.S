// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: GPL-3.0-or-later

// Startup code: the cpu starts at 0x80000000 after reset
    .section .text.start
    .global _start
_start:
    la    sp, _stack_top

    // clear .bss
    la    a0, _bss_start
    la    a1, _bss_end
1:  bgeu  a0, a1, 2f
    sw    zero, 0(a0)
    addi  a0, a0, 4
    j     1b

2:  call  main
3:  j     3b
