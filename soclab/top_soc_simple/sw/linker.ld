/*
 * SPDX-FileCopyrightText: 2026 Friedrich Beckmann
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

/* The RAM size has to match ramBytes in top_soc_simple/src/top_soc_simple.scala */
MEMORY
{
  RAM (rwx) : ORIGIN = 0x80000000, LENGTH = 16K
}

ENTRY(_start)

SECTIONS
{
  .text : {
    *(.text.start)
    *(.text*)
  } > RAM

  .rodata : {
    *(.rodata*)
    *(.srodata*)
  } > RAM

  /* .data is part of the RAM init values, so no copy is needed.
     Note: pressing the reset key does not restore modified .data values. */
  .data : {
    *(.data*)
    *(.sdata*)
  } > RAM

  .bss (NOLOAD) : {
    . = ALIGN(4);
    _bss_start = .;
    *(.bss*)
    *(.sbss*)
    *(COMMON)
    . = ALIGN(4);
    _bss_end = .;
  } > RAM

  _stack_top = ORIGIN(RAM) + LENGTH(RAM);
}
