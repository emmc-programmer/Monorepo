// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_soc_simple

import spinal.core._
import spinal.core.sim._

import java.io.File

// Runs the firmware built with -DSIM (short blink period, see build.mill)
// prints the UART output and checks the message and that LEDG(0) blinks
object top_soc_simple_sim extends App {
  val firmware = new File(sys.props("firmwareElf"))
  Config.sim.compile(top_soc_simple(firmware)).doSim { dut =>
    val ns     = timeToLong(1 ns)
    val period = 20 * ns  // 20 ns = 50 MHz clock

    dut.io.CLOCK_50 #= false
    dut.io.KEY      #= 0xE  // KEY(0)=0: reset active
    dut.io.SW       #= 0x2A5
    dut.io.UART_RXD #= true

    fork {
      while (true) {
        dut.io.CLOCK_50 #= true
        sleep(period / 2)
        dut.io.CLOCK_50 #= false
        sleep(period / 2)
      }
    }

    // Receives the bytes the SoC sends on UART_TXD (115200 baud, 8N1)
    val baudPeriod = timeToLong(1 sec) / 115200
    val received   = new StringBuilder
    fork {
      waitUntil(dut.io.UART_TXD.toBoolean)
      while (true) {
        waitUntil(!dut.io.UART_TXD.toBoolean)  // start bit
        sleep(baudPeriod * 3 / 2)              // middle of the first data bit
        var byte = 0
        for (bit <- 0 until 8) {
          if (dut.io.UART_TXD.toBoolean) byte |= 1 << bit
          sleep(baudPeriod)
        }
        received += byte.toChar
        print(byte.toChar)
      }
    }

    fork {
      sleep(4000000L * ns)  // 4 ms
      simFailure("timeout")
    }

    sleep(5 * period)  // hold reset for 5 cycles
    dut.io.KEY #= 0xF  // KEY(0)=1: release reset

    waitUntil(received.endsWith("\n"))
    assert(received.toString == "Hello from VexiiRiscv!\r\n", "wrong UART message")

    // Wait for 4 changes of LEDG(0)
    for (i <- 0 until 4) {
      val led = dut.io.LEDG.toInt & 1
      waitUntil((dut.io.LEDG.toInt & 1) != led)
      println(s"\nLEDG(0) = ${1 - led} at ${simTime() / ns} ns")
    }
    assert(dut.io.LEDR.toInt == 0x2A5, "LEDR does not show SW")
    simSuccess()
  }
}
