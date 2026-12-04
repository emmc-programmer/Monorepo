<!--
SPDX-FileCopyrightText: 2026 Friedrich Beckmann
SPDX-License-Identifier: CC-BY-SA-4.0
-->

# SoC Lab

This lab uses [SpinalHDL](https://spinalhdl.github.io/SpinalDoc-RTD/master/index.html) for the System-on-Chip course. The build system is based on [mill](https://mill-build.org).

## Clone the repository

This repository uses git submodules (VexiiRiscv, which in turn includes SpinalHDL). Clone with:

```
git clone --recurse-submodules https://caeis.etech.fh-augsburg.de/beckmanf/soclab.git
```

If you already cloned without `--recurse-submodules`, initialise the submodules afterwards:

```
git submodule update --init --recursive
```

When pulling updates that change the pinned submodule versions, run:

```
git pull
git submodule update --recursive
```

After updating the VexiiRiscv submodule, check whether the Scala version in
`ext/VexiiRiscv/ext/SpinalHDL/project/version.conf` (field `compilers`) has changed
and update `spinalScalaVersion` in `build.mill` accordingly.

## Install dependencies

You need to install quartus and the spinalhdl environment. I assume you have the
virtual cae environment with user caeuser such that you can become root via sudo.

```
sudo apt install ansible
git clone https://github.com/fredowski/vcae.git
cd vcae/ansible
ansible-playbook quartus-package.yaml
ansible-playbook spinalhdl.yaml
```

## How to use this

The getting started module is "top_simple". The Scala source code is in "top_simple/src/top_simple.scala". The module directly uses the toplevel FPGA pins, i.e. no module hierachy.

### Generate VHDL from Scala

```
mill top_simple.generateVhdl
```

This generates the VHDL file from top_simple.scala. As the VHDL file is generated, mill stores it
in "out/top_simple/generateVhdl.dest/top_simple.vhd".

### Generate a Quartus project file and open Quartus GUI

The Quartus project file "top_simple.qpf" contains the project definitions for synthesis
like the vhdl source file, pin definitions, FPGA device and some other settings.

```
mill top_simple.quartusgui
```
This will

  * Generate the VHDL file from the scala file
  * Build a Quartus Project File (top_simple.qpf)
  * Open the Quartus GUI with that project file

The quartus project directory is generated and located at "out/top_simple/qproject.dest" and contains the "top_simple.qpf" file.

### Run the Quartus synthesis and create the .sof file

The .sof file is the "SRAM-object file" which contains the FPGA configuration for the Intel/Altera FPGA. That will then be downloaded to the FPGA with the USB-Blaster programmer.

```
mill top_simple.synthesis
```

This will take the following files

  * Generated VHDL file
  * Generated Quartus Project file "top_simple.qpf"
  * SDC file in "top_simple/pnr/top_simple.sdc"
  * Pin Configuration file in "top_simple/pnr/top_simple_pins.tcl"

and produce the top_simple.sof file in "out/top_simple/qproject.dest"

### Program the FPGA with USB-Blaster

```
mill top_simple.prog
```

This will take the .sof file and download it to the FPGA. You need to attach the USB cable
to the FPGA board for this to work. Make sure that the usb device is visible inside your
virtual machine if you run this in a virtual machine.

### Lattice ECP5 Versa board (yosys, nextpnr, Project Trellis)

The ECP5 flow targets the ECP5-5G Versa board (LFE5UM5G-45F-8BG381) and needs an LPF constraint file in "top_simple/pnr/top_simple.lpf". So far only "top_simple" has one.

```
mill top_simple.latsyn
```

This generates the VHDL file, runs synthesis (yosys with the ghdl plugin), place and route and creates the bitstream "out/top_simple/latsyn.dest/top_simple.bit". The logs are in the same directory.

```
mill top_simple.latprog
```

This loads the bitstream into the FPGA SRAM with openFPGALoader via the USB port of the board. The design is lost at power-off. If the FPGA is not detected, check that jumper J50 bypasses the ispCLOCK chip (connect pins 1-2 and 3-5).

On the Versa board the switches read 0 when ON and the LEDs light up when driven 0, unlike on the DE1 board.

### Run the simulation (Spinal Testbench)

The simulation testbench is also described in SpinalHDL. See as an example

[top_lfsr/src/top_lfsr_sim.scala](top_lfsr/src/top_lfsr_sim.scala)

To run the simulation:

```
mill top_lfsr.sim
``` 

To open the gtkwave waveform viewer

```
mill top_lfsr.simwave
```

### Run the simulation (VHDL Testbench)

It is also possible to run a VHDL testbench. See as an example

[top_lfsr/sim/top_lfsr_tb.vhd](top_lfsr/sim/top_lfsr_tb.vhd)

To run the simulation:

```
mill top_lfsr.ghdlsim
``` 

To open the gtkwave waveform viewer

```
mill top_lfsr.ghdlsimwave
```

### Run a simulation of a component (lfsr)

```
mill top_lfsr.lfsrsim
```

runs a simulation on the lfsr component which is instantiated in the
top_lfsr component. The spinal testbench is in [lfsr_sim.scala](top_lfsr/src/lfsr_sim.scala). This uses the default clockdomain behaviour which controls rst_n and clock.

This component simulation has a special entry in build.mill while the toplevel simulations are covered by a trait.
## A simple VexiiRiscv SoC (top_soc_simple)

[soc_simple](top_soc_simple/src/soc_simple.scala) is a minimal SoC
with a [VexiiRiscv](https://github.com/SpinalHDL/VexiiRiscv) rv32i cpu. The DE1 toplevel
[top_soc_simple](top_soc_simple/src/top_soc_simple.scala) generates clk (50 MHz) and the
synchronized reset rst_n and instantiates soc_simple:

| Address      | Peripheral                                   |
|--------------|----------------------------------------------|
| 0x80000000   | 16 KiB on-chip RAM, preloaded with the firmware |
| 0x10001000   | UART 115200 baud 8N1 (UART_TXD, UART_RXD)    |
| 0x10002000   | GPIO: LEDR, LEDG, SW, KEY ([gpio.scala](top_soc_simple/src/gpio.scala)) |
| 0x10010000   | CLINT timer (mtime counts clk cycles)        |

KEY(0) is the reset. The firmware in [top_soc_simple/sw](top_soc_simple/sw) sends
"Hello from VexiiRiscv!" on the UART, blinks LEDG(0) and shows the switches on LEDR.

The firmware is compiled with the riscv gcc toolchain. Install it with the ansible playbook
from the vcae repository:

```
ansible-playbook riscv-toolchain.yaml
```

The firmware is compiled before the VHDL generation and loaded into the RAM init values
of the generated VHDL file. So after a change in the C code, just run the synthesis again:

```
mill top_soc_simple.firmware      # compile only, see out/top_soc_simple/firmware.dest/firmware.lst
mill top_soc_simple.synthesis
mill top_soc_simple.prog
```

Connect the RS232 port of the DE1 board to a serial terminal (115200 baud), e.g.
`picocom -b 115200 /dev/ttyUSB0`.

The simulation uses Verilator (GHDL is too slow for a cpu) and runs the firmware
compiled with `-DSIM`, which uses a short blink period:

```
mill top_soc_simple.sim
mill top_soc_simple.simwave
```

There is also a VHDL testbench [top_soc_simple_tb.vhd](top_soc_simple/sim/top_soc_simple_tb.vhd)
for a standalone GHDL simulation (about one minute). It uses a separately generated VHDL file
with the `-DSIM` firmware (out/top_soc_simple/generateVhdlSim.dest). The waveform is written
in the FST format, which gtkwave reads directly:

```
mill top_soc_simple.ghdlsim
mill top_soc_simple.ghdlsimwave
```

## License

This repository uses different licenses for hardware, software and documentation.
Each file carries an [SPDX](https://spdx.dev) identifier, and the license texts are
in the [LICENSES](LICENSES) directory, following the [REUSE](https://reuse.software) specification.

| Content | License |
|---------|---------|
| Hardware descriptions: SpinalHDL sources and testbenches (`*/src`, `*/sim`), constraint and pin files (`*/pnr`) | [CERN-OHL-S-2.0](LICENSES/CERN-OHL-S-2.0.txt) |
| Software: firmware (`*/sw`), build scripts (`build.mill`, `ext/package.mill`, `scripts`) | [GPL-3.0-or-later](LICENSES/GPL-3.0-or-later.txt) |
| Documentation: `README.md`, `doc` | [CC-BY-SA-4.0](LICENSES/CC-BY-SA-4.0.txt) |

The VexiiRiscv submodule in `ext/VexiiRiscv` (including SpinalHDL) is a separate project
with its own license (MIT).
