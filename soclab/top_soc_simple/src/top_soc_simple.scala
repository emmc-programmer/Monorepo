// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_soc_simple

import spinal.core._
import spinal.lib._
import spinal.lib.com.eth.Gmii

import java.io.File

// DE1 board toplevel with the soc_simple SoC (see soc_simple.scala)
case class top_soc_simple(firmware: File) extends Component {
  val io = new Bundle {
    val CLOCK_50 = in  Bool()
    val KEY      = in  Bits(4 bits)
    val SW       = in  Bits(10 bits)
    val LEDR     = out Bits(10 bits)
    val LEDG     = out Bits(8 bits)
    val UART_TXD = out Bool()
    val UART_RXD = in  Bool()
    val ETHERNET = slave(Gmii())
    //val ETHERNET = master(Gmii())
 }
  // Remove io_ from the port names in generated vhdl code
  noIoPrefix()

  val clk = Bool()
  clk := io.CLOCK_50

  // KEY(0) is the reset button (low active). The release of the reset
  // is synchronized to clk.
  val rst_n_async = Bool()
  rst_n_async := io.KEY(0)
  val rst_n = ResetCtrl.asyncAssertSyncDeassert(
    input          = rst_n_async,
    clockDomain    = ClockDomain(clk),
    inputPolarity  = LOW,
    outputPolarity = LOW
  )

  val coreclockdomain = ClockDomain(clk, rst_n, frequency = FixedFrequency(50 MHz))
  val coreArea = new ClockingArea(coreclockdomain) {
    val soc = soc_simple(firmware)
    soc.io.ethernet <> io.ETHERNET
    soc.io.key_i      := io.KEY
    soc.io.sw_i       := io.SW
    io.LEDR           := soc.io.ledr_o
    io.LEDG           := soc.io.ledg_o
    io.UART_TXD       := soc.io.uart_txd_o
    soc.io.uart_rxd_i := io.UART_RXD
  }
}

// The following defines the vhdl and verilog code generation.
// The firmware ELF file is given by the java property firmwareElf (see build.mill).
object genverilog extends App {
  Config.spinal.generateVerilog(top_soc_simple(new File(sys.props("firmwareElf"))))
}

object genvhdl extends App {
  Config.spinal.generateVhdl(top_soc_simple(new File(sys.props("firmwareElf"))))
}
