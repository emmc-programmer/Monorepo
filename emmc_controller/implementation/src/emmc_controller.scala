
package emmc_controller

import spinal.core._
import spinal.lib._
import spinal.lib.fsm._

case class emmc_controller() extends Component {

  // --------------------------------------------------
  // Controller Interface
  // --------------------------------------------------

  val io = new Bundle {
    val clk   = in Bool()
    val reset = in Bool()
    val start = in Bool()

    val busy  = out Bool()
    val done  = out Bool()
    val cmd   = out Bool()

    // Temporary command formatter test interface
    val commandIndex = in Bits(6 bits)
    val argument     = in Bits(32 bits)
    val commandFrame = out Bits(48 bits)
  }

  // --------------------------------------------------
  // eMMC Command Formatter
  // --------------------------------------------------

  // Command header:
  // Start bit + Transmission bit
  // + Command index + Argument
  // Total = 40 bits

  val commandHeader =
    B"1'b0" ## B"1'b1" ## io.commandIndex ## io.argument

  // CRC7 calculation
  // Polynomial: x^7 + x^3 + 1
  // Polynomial value: 0x09
  // Initial CRC value: 0

  var crc = B(0, 7 bits)

  for (i <- 0 until 40) {

    val feedback = crc(6) ^ commandHeader(39 - i)

    crc =
      (crc(5 downto 0) ## B"1'b0") ^
      Mux(
        feedback,
        B(0x09, 7 bits),
        B(0, 7 bits)
      )
  }

  // Complete 48-bit command frame
  io.commandFrame := commandHeader ## crc ## B"1'b1"

  // --------------------------------------------------
  // Controller FSM and CMD Transmitter
  // --------------------------------------------------

  val controllerArea = new ClockingArea(
    ClockDomain(io.clk, io.reset)
  ) {

    // Create the transmitter component
    val transmitter = new CmdTransmitter

    // Connect the command formatter to the transmitter
    transmitter.io.frame := io.commandFrame

    // --------------------------------------------------
    // Controller FSM
    // --------------------------------------------------

    val fsm = new StateMachine {

      val IDLE          = new State with EntryPoint
      val INIT          = new State
      val READY         = new State
      val DONE          = new State
      val WAIT_START_LOW = new State

      // Wait for a start request
      IDLE.whenIsActive {
        when(io.start) {
          goto(INIT)
        }
      }

      // Transmit the 48-bit command
      INIT.whenIsActive {
        when(transmitter.io.done) {
          goto(READY)
        }
      }

      // Temporary operation stage
      READY.whenIsActive {
        goto(DONE)
      }

      // Completion state
      DONE.whenIsActive {
        goto(WAIT_START_LOW)
      }

      // Wait until start becomes LOW
      WAIT_START_LOW.whenIsActive {
        when(!io.start) {
          goto(IDLE)
        }
      }
    }

    // Start transmitter only while FSM is in INIT
    transmitter.io.start := fsm.isActive(fsm.INIT)

    // Connect transmitter CMD output to controller output
    io.cmd := transmitter.io.cmd

    // Controller status outputs
    io.busy := fsm.isActive(fsm.INIT) ||
                fsm.isActive(fsm.READY)

    io.done := fsm.isActive(fsm.DONE)
  }
}

// --------------------------------------------------
// Generate VHDL
// --------------------------------------------------

object genvhdl extends App {
  Config.spinal.generateVhdl(emmc_controller())
}
