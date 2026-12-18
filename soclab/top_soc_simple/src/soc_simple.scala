// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_soc_simple

import spinal.core._
import spinal.core.fiber.Fiber
import spinal.lib._
import spinal.lib.bus.tilelink
import spinal.lib.bus.tilelink.fabric.Node
import spinal.lib.com.uart._
import spinal.lib.misc.{Elf, InterruptNode, TilelinkClintFiber}
import spinal.lib.com.eth.PhyParameter
import spinal.lib.com.eth.sg.{MacSgParam, MacSgFiber}
import spinal.lib.misc.plic.TilelinkPlicFiber
import spinal.lib.system.dma.sg2.{DmaSgReadOnlyParam, DmaSgWriteOnlyParam}
import vexiiriscv.ParamSimple
import vexiiriscv.soc.TilelinkVexiiRiscvFiber
import spinal.core.fiber.hardFork
import spinal.lib.com.eth.Gmii

import java.io.File
import scala.collection.mutable.ArrayBuffer

// TilelinkVexiiRiscvFiber appends plugins to the list while it iterates over it.
// Scala 2.13 detects this as an error, so iterate over a copy of the list.
class PluginBuffer[T](init: Seq[T]) extends ArrayBuffer[T] {
  this ++= init
  override def foreach[U](f: T => U): Unit = toList.foreach(f)
}

// A very simple SoC, all memories and peripherals are tilelink slaves
//
//   VexiiRiscv  iBus --+                    +--- RAM 16 KiB  0x80000000 (preloaded with the firmware)
//   (rv32i)     dBus --+-- mainBus ---------+
//                                           +--- peripheral bus (32 bit)
//                                                  +--- UART   0x10001000
//                                                  +--- GPIO   0x10002000 (LEDR, LEDG, SW, KEY)
//                                                  +--- CLINT  0x10010000 (timer)
//
// The firmware (top_soc_simple/sw) is compiled first and its ELF file is
// loaded into the RAM init values of the generated VHDL. The RAM therefore
// works like a ROM after FPGA configuration.
//
// The SoC uses the clock domain of the parent component (clk, rst_n).
// The clock frequency of that clock domain is used for the UART baudrate.
case class soc_simple(firmware: File) extends Component {
  val io = new Bundle {
    val key_i      = in  Bits(4 bits)
    val sw_i       = in  Bits(10 bits)
    val ledr_o     = out Bits(10 bits)
    val ledg_o     = out Bits(8 bits)
    val uart_txd_o = out Bool()
    val uart_rxd_i = in  Bool()

    //val ethernet = master(Gmii())
    val ethernet = slave(Gmii()) 

}

  // The CPU configuration: rv32i, no caches, no debug
  val param = new ParamSimple()
  param.fetchForkAt   = 1    // some pipelining on the buses to increase FMax
  param.lsuPmaAt      = 1
  param.lsuForkAt     = 1
  param.relaxedBranch = true

  val ramBytes = 16 KiB  // has to match top_soc_simple/sw/linker.ld

// Ethernet MAC and DMA configuration
val ethPhyParam = PhyParameter(
  txDataWidth = 8,
  rxDataWidth = 8
)

val ethTxDmaParam = DmaSgReadOnlyParam(
  addressWidth = 32,
  dataWidth = 32,
  blockSize = 64,
  bufferBytes = 4096,
  pendingSlots = 2
)

val ethRxDmaParam = DmaSgWriteOnlyParam(
  addressWidth = 32,
  dataWidth = 32,
  blockSize = 64,
  bufferBytes = 4096,
  pendingSlots = 2,
  bsbDataBytes = 2
)
  val mainBus = Node()
// Ethernet MAC control registers
// ethernet.ctrl at 0x10003000 of bus

// Interrupt controller for Ethernet DMA
//val plic = new TilelinkPlicFiber()

// Connect Ethernet DMA masters to the main SoC bus
//mainBus << ethernet.txMem
//mainBus << ethernet.rxMem

// Ethernet MAC with scatter-gather DMA
val ethernet = new MacSgFiber(
  p = new MacSgParam(
    phyParam = ethPhyParam,
    txDmaParam = ethTxDmaParam,
    txBufferBytes = 4096,
    rxDmaParam = ethRxDmaParam,
    rxBufferBytes = 4096,
    rxUpsizedBytes = 2
  ),
  txCd = ClockDomain.current,
  rxCd = ClockDomain.current
)
//ethernet.logic.phy <> io.ethernet
//ethernet.logic.phy <> io.ethernet

hardFork(
         ethernet.logic.phy.setName("ethernet")
        )


// Connect Ethernet DMA masters to the main SoC bus
mainBus << ethernet.txMem
mainBus << ethernet.rxMem

  val cpu = new TilelinkVexiiRiscvFiber(new PluginBuffer(param.plugins().toSeq))
  mainBus << cpu.buses
  cpu.dBus.setDownConnection(a = StreamPipe.S2M)
  // There is no interrupt controller, so no external interrupt
//  val noInterrupt = InterruptNode.master()
//  noInterrupt.flag := False
//  cpu.priv.get.mei << noInterrupt

  val ram = new tilelink.fabric.RamFiber(ramBytes)
  ram.up at 0x80000000L of mainBus

  val peripheral = new Area {
    // All peripherals use a 32 bit bus
    val bus = Node()
    bus.forceDataWidth(32)
    bus << mainBus
    bus.setUpConnection(a = StreamPipe.HALF, d = StreamPipe.HALF)

// Ethernet MAC control registers
ethernet.ctrl at 0x10003000 of bus

    // Timer: the CLINT (Core Local Interruptor) from the SpinalHDL library is
    // the standard RISC-V timer:
    //   0xBFF8 mtime    : 64 bit counter, +1 every clk cycle
    //   0x4000 mtimecmp : timer interrupt when mtime >= mtimecmp
    //   0x0000 msip     : software interrupt
    // cpu.bind connects the timer and software interrupt to the cpu.
    val clint = new TilelinkClintFiber()
    clint.node at 0x10010000 of bus
    val cpuClint = cpu.bind(clint)

// PLIC for Ethernet DMA interrupts
val plic = new TilelinkPlicFiber()
plic.node at 0x10C00000 of bus

// Connect PLIC interrupt output to CPU
val cpuPlic = cpu.bind(plic)

// Register Ethernet DMA interrupt sources
plic.mapUpInterrupt(1, ethernet.txInterrupt)
plic.mapUpInterrupt(2, ethernet.rxInterrupt)


    // UART 115200 baud, 8N1
    val uart = new Area {
      val node = Node.slave()
      node at 0x10001000 of bus

      val config = UartCtrlMemoryMappedConfig(
        uartCtrlConfig = UartCtrlGenerics(),
        initConfig = UartCtrlInitConfig(
          baudrate   = 115200,
          dataLength = 7, // 8 bits
          parity     = UartParityType.NONE,
          stop       = UartStopType.ONE
        )
      )

      val logic = Fiber build new Area {
        node.m2s.supported.load(TilelinkUartCtrl.getTilelinkSupport(node.m2s.proposed))
        node.s2m.none()

        val core = TilelinkUartCtrl(config, node.bus.p)
        core.io.bus <> node.bus
        io.uart_txd_o := core.io.uart.txd
        core.io.uart.rxd := io.uart_rxd_i
      }
    }

    // GPIO for leds, switches and keys (see gpio.scala)
    val gpioPort = new Area {
      val node = Node.slave()
      node at 0x10002000 of bus

      // The bus parameters are only known after the interconnect negotiation,
      // so the gpio component is created later in a Fiber build thread
      val logic = Fiber build new Area {
        node.m2s.supported.load(gpio.getSupported(node.m2s.proposed))
        node.s2m.none()

        val core = gpio(node.bus.p)
        core.io.bus <> node.bus
        io.ledr_o := core.io.ledr_o
        io.ledg_o := core.io.ledg_o
        core.io.sw_i  := io.sw_i
        core.io.key_i := io.key_i
      }
    }
  }

  // Load the firmware into the RAM init values
  val patcher = Fiber patch new Area {
    new Elf(firmware, param.xlen).init(ram.thread.logic.mem, 0x80000000L)
  }
}
