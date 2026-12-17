
package emmc_controller.clock

import spinal.core._

class EmmcClock extends Component {

  val io = new Bundle {
    val enable = in Bool()

    // Number of 100 MHz cycles between eMMC clock transitions.
    val halfPeriodCycles = in UInt(16 bits)

    val emmcClk = out Bool()

    // One-cycle pulses in the 100 MHz clock domain.
    val risingEdge = out Bool()
    val fallingEdge = out Bool()
  }

  // Counter for clock division.
  val counter = Reg(UInt(16 bits)) init(0)

  // Registered eMMC clock output.
  val clkReg = Reg(Bool()) init(False)

  // Default outputs.
  io.emmcClk := clkReg
  io.risingEdge := False
  io.fallingEdge := False

  when(!io.enable || io.halfPeriodCycles === 0) {
    counter := 0
    clkReg := False
  } otherwise {

    when(counter === (io.halfPeriodCycles - 1)) {
      counter := 0

      when(!clkReg) {
        clkReg := True
        io.risingEdge := True
      } otherwise {
        clkReg := False
        io.fallingEdge := True
      }

    } otherwise {
      counter := counter + 1
    }
  }
}
