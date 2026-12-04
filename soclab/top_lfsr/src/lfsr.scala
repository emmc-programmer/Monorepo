// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_lfsr

import spinal.core._

case class lfsr() extends Component {
  val io = new Bundle {
    val en_i = in Bool()
    val rnd_o  = out UInt(4 bits)
  }
  // This is one step in the lfsr register implementing the
  // polynomial. Here a 10 bit maximum length lfsr x^10 + x^7 + 1.
  def step(state: Bits): Bits = {
    val fb = state(9) ^ state(6)
    state(8 downto 0) ## fb
  }
  // advance implements n steps and advances the lfsr
  // by n steps in one clock cycle
  // foldLeft reduces a collection to a single value by
  // applying a function repeatedly, carrying an accumulator from left to right.
  // (0 until n) — a collection of n elements: 0, 1, 2, ..., n-1
  // state — the initial accumulator value
  // (s, _) => step(s) — the function applied at each step:
  // s is the current accumulator, _ is the collection element (ignored here)
  def advance(state: Bits, n: Int): Bits = {
    (0 until n).foldLeft(state)((s, _) => step(s))
  }
  // The lfsr register
  val sr = Reg(Bits(10 bits)) init 1
  val sr_next = advance(sr, 4)

  when (io.en_i) {
    sr := sr_next
  }
  // Map the register content to the output
  io.rnd_o := sr(3 downto 0).asUInt
}
