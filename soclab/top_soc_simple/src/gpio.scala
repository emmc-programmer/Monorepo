// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_soc_simple

import spinal.core._
import spinal.lib._
import spinal.lib.bus.tilelink

// GPIO peripheral for the leds, switches and keys of the DE1 board
//
// Registers (32 bit accesses only):
//   0x00 LEDR (read/write)
//   0x04 LEDG (read/write)
//   0x08 SW   (read)
//   0x0C KEY  (read)
case class gpio(p: tilelink.BusParameter) extends Component {
  val io = new Bundle {
    val bus    = slave(tilelink.Bus(p))
    val ledr_o = out Bits(10 bits)
    val ledg_o = out Bits(8 bits)
    val sw_i   = in  Bits(10 bits)
    val key_i  = in  Bits(4 bits)
  }

  // The SlaveFactory decodes the tilelink requests and
  // creates the register read/write logic
  val regs = new tilelink.SlaveFactory(io.bus, allowBurst = false)

  // Output registers, the cpu can write and read them
  val ledr = regs.createReadAndWrite(Bits(10 bits), address = 0x00) init(0)
  val ledg = regs.createReadAndWrite(Bits(8 bits),  address = 0x04) init(0)
  io.ledr_o := ledr
  io.ledg_o := ledg

  // Input registers: the switches and keys are not synchronous to clk,
  // so two flip flops (BufferCC) synchronize them before the cpu reads them
  val sw  = BufferCC(io.sw_i)
  val key = BufferCC(io.key_i)
  regs.read(sw,  address = 0x08)
  regs.read(key, address = 0x0C)
}

object gpio {
  // The bus features the gpio supports: 16 bytes address space, 32 bit data, no bursts
  def getSupported(proposed: tilelink.M2sSupport) = tilelink.SlaveFactory.getSupported(
    addressWidth = 4,
    dataWidth    = 32,
    allowBurst   = false,
    proposed     = proposed
  )
}
