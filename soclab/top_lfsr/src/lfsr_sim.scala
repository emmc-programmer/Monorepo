// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_lfsr

import spinal.core._
import spinal.core.sim._
import scala.math._

object lfsr_sim extends App {
  Config.simNoWave.compile(lfsr()).doSim { dut =>
    val period = 20000000  // 20 ns at 1 fs/unit
    val N = 10000

    dut.clockDomain.forkStimulus(period)
    dut.io.en_i #= false
    dut.clockDomain.waitRisingEdge(5)
    dut.io.en_i #= true

    val samples   = Array.fill(N)(0)
    val reportEvery = 100000
    for (i <- 0 until N) {
      dut.clockDomain.waitRisingEdge()
      samples(i) = dut.io.rnd_o.toInt
      if ((i + 1) % reportEvery == 0)
        println(f"progress: ${i + 1}%,d / $N%,d (${(i + 1) * 100 / N}%%)")
    }

    // Histogram
    val counts   = Array.fill(16)(0)
    samples.foreach(v => counts(v) += 1)
    val maxCount = counts.max
    val expected = N / 16.0
    val histCi   = 2.576 * sqrt(N * (1.0/16) * (15.0/16))
    val histLo   = expected - histCi
    val histHi   = expected + histCi
    println(s"\n--- Histogram of rnd_o over $N samples ---")
    println(f"    expected: ${expected.toInt}%5d  99%% CI: [${histLo.toInt}%5d, ${histHi.toInt}%5d]")
    for (v <- 0 until 16) {
      val bar  = "#" * (40 * counts(v) / maxCount)
      val flag = if (counts(v) < histLo || counts(v) > histHi) "  <<< outside CI" else ""
      println(f"$v%2d: ${counts(v)}%5d |$bar$flag")
    }

    // Autocorrelation (Pearson)
    val mean     = samples.sum.toDouble / N
    val variance = samples.map(x => (x - mean) * (x - mean)).sum / N
    val ci       = 2.0 / sqrt(N)
    println(f"\n--- Autocorrelation (±${ci}%.4f is 95%% CI for true RNG) ---")
    for (range <- Seq(240 to 260, 500 to 520, 1010 to 1030)) {
      println(s"lags ${range.start}..${range.end}:")
      for (lag <- range) {
        val n    = N - lag
        val ac   = (0 until n).map(i => (samples(i) - mean) * (samples(i + lag) - mean)).sum / (n * variance)
        val flag = if (abs(ac) > ci) "  <<< outside CI" else ""
        println(f"  lag $lag%4d: $ac%+.4f$flag")
      }
    }

    simSuccess()
  }
}
