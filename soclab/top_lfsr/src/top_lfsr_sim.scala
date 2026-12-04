// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_lfsr

import spinal.core._
import spinal.core.sim._

object top_lfsr_sim extends App {
  Config.sim.compile(top_lfsr()).doSim { dut =>
    val ns     = 1000000  // 1 ns in fs (default GHDL time unit is 1 fs)
    val period = 20 * ns  // 20 ns = 50 MHz clock

    dut.io.CLOCK_50 #= false
    dut.io.KEY      #= 0xC  // KEY(0)=0: reset active, KEY(1)=0: enable off
    dut.io.SW       #= 0

    fork {
      while (true) {
        dut.io.CLOCK_50 #= true
        sleep(period / 2)
        dut.io.CLOCK_50 #= false
        sleep(period / 2)
      }
    }

    sleep(5 * period)   // hold reset for 5 cycles
    dut.io.KEY #= 0xD   // KEY(0)=1: release reset
    sleep(10 * period)
    dut.io.KEY #= 0xF    // KEY(1)=1: enable LFSR
    sleep(100 * period)  // run for 100 cycles
    simSuccess()
  }
}
