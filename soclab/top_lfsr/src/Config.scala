// SPDX-FileCopyrightText: 2026 Friedrich Beckmann
// SPDX-License-Identifier: CERN-OHL-S-2.0

package top_lfsr

import spinal.core._
import spinal.core.sim._

object Config {
  def spinal = SpinalConfig(
    targetDirectory = sys.props.getOrElse("spinalTargetDir", "top_lfsr/gen"),
    defaultConfigForClockDomains = ClockDomainConfig(
      resetKind        = ASYNC,
      resetActiveLevel = LOW
    ),
    onlyStdLogicVectorAtTopLevelIo = false
  )

  def sim = SimConfig.withGhdl.withConfig(spinal).withVcdWave
    .workspacePath(".")

  def simNoWave = SimConfig.withGhdl.withConfig(spinal)
    .workspacePath(".")
}
