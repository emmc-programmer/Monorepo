# Ethernet Integration – SoC

This document summarizes the source-code modifications made for the initial Ethernet MAC and DMA integration into the VexiiRiscV-based SoC.

## Source Code Modifications

| File | Changes |
|---|---|
| `src/soc_simple.scala` | Added Ethernet-related imports for GMII, `MacSgFiber`, DMA parameters, PLIC, and Fiber support. |
| `src/soc_simple.scala` | Added a GMII Ethernet interface to the SoC IO bundle. |
| `src/soc_simple.scala` | Configured 8-bit TX and RX PHY data widths. |
| `src/soc_simple.scala` | Added TX and RX scatter-gather DMA configurations with 32-bit address/data widths, 64-byte block size, 4096-byte buffers, and 2 pending slots. |
| `src/soc_simple.scala` | Instantiated `MacSgFiber` with the configured PHY and DMA parameters. |
| `src/soc_simple.scala` | Connected Ethernet TX and RX DMA master interfaces to the main TileLink bus. |
| `src/soc_simple.scala` | Mapped Ethernet MAC control registers at `0x10003000` on the peripheral bus. |
| `src/soc_simple.scala` | Added a TileLink PLIC at `0x10C00000` and connected Ethernet TX/RX interrupts to interrupt IDs 1 and 2. |
| `src/soc_simple.scala` | Connected the PLIC to the CPU and commented out the previous external interrupt tie-off. |
| `src/soc_simple.scala` | Added Fiber-based GMII interface export. |
| `src/top_soc_simple.scala` | Added a GMII Ethernet interface to the top-level wrapper and connected it to the SoC. |
