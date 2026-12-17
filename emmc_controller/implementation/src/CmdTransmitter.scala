
package emmc_controller

import spinal.core._

class CmdTransmitter extends Component {

  val io = new Bundle {
    val start = in Bool()
    val frame = in Bits(48 bits)

    val cmd   = out Bool()
    val busy  = out Bool()
    val done  = out Bool()
  }

  // Register that stores the 48-bit command frame
  val shiftReg = Reg(Bits(48 bits)) init(0)

  // Counts the transmitted bits: 0 to 47
  val bitCounter = Reg(UInt(6 bits)) init(0)

  // Indicates that transmission is active
  val transmitting = Reg(Bool()) init(False)

  // Default output values
  io.cmd  := True
  io.busy := transmitting
  io.done := False

  // Load the command frame when transmission starts
  when(io.start && !transmitting) {
    shiftReg := io.frame
    bitCounter := 0
    transmitting := True
  }

  // Transmit one bit per clock cycle
  when(transmitting) {

    // Send the most significant bit first
    io.cmd := shiftReg(47)

    // Shift the frame left by one bit
    shiftReg := shiftReg(46 downto 0) ## B"1'b1"

    // Count transmitted bits
    bitCounter := bitCounter + 1

    // Finish after transmitting 48 bits
    when(bitCounter === 47) {
      transmitting := False
      io.done := True
    }
  }
}
