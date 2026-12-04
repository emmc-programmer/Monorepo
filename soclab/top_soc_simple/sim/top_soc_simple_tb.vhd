-- SPDX-FileCopyrightText: 2026 Friedrich Beckmann
-- SPDX-License-Identifier: CERN-OHL-S-2.0

library ieee;
use ieee.std_logic_1164.all;
use ieee.numeric_std.all;
use std.textio.all;

-- Testbench for top_soc_simple with the simulation firmware (-DSIM, short blink period).
-- Prints the UART output, checks that LEDG(0) blinks and that LEDR shows SW.
entity top_soc_simple_tb is
end top_soc_simple_tb;

architecture behav of top_soc_simple_tb is

  signal clk      : std_logic := '0';
  signal key      : std_logic_vector(3 downto 0) := (others => '1');
  signal sw       : std_logic_vector(9 downto 0) := "1010100101";
  signal ledr     : std_logic_vector(9 downto 0);
  signal ledg     : std_logic_vector(7 downto 0);
  signal uart_txd : std_logic;
  signal uart_rxd : std_logic := '1';

  -- 115200 baud
  constant bit_time : time := 1 sec / 115200;

  -- set by the uart receiver when the end of line ('\n') was received
  signal line_done : boolean := false;

begin

  uut : entity work.top_soc_simple port map (
    CLOCK_50 => clk,
    KEY      => key,
    SW       => sw,
    LEDR     => ledr,
    LEDG     => ledg,
    UART_TXD => uart_txd,
    UART_RXD => uart_rxd
  );

  -- 50 MHz clock: 20 ns period
  clk <= not clk after 10 ns;

  -- UART receiver: 8 data bits, no parity, 1 stop bit
  -- Collects the received characters and prints them as one line
  uart_rx : process
    variable data : std_logic_vector(7 downto 0);
    variable l    : line;
  begin
    wait until uart_txd = '0';         -- start bit
    wait for bit_time + bit_time / 2;  -- middle of the first data bit
    for i in 0 to 7 loop
      data(i) := uart_txd;
      wait for bit_time;
    end loop;
    case to_integer(unsigned(data)) is
      when 13 => null;                 -- '\r'
      when 10 =>                       -- '\n'
        report "UART: " & l.all;
        deallocate(l);
        line_done <= true;
      when others =>
        write(l, character'val(to_integer(unsigned(data))));
    end case;
  end process;

  stim : process
  begin
    -- Assert reset: KEY(0)='0' (active low)
    key(0) <= '0';
    wait for 100 ns;

    -- Release reset
    key(0) <= '1';

    -- The firmware first sends the message ...
    wait until line_done for 4 ms;
    assert line_done report "no UART message received" severity failure;

    -- ... and then blinks LEDG(0)
    for i in 1 to 4 loop
      wait on ledg for 100 us;
      report "LEDG(0) = " & std_logic'image(ledg(0));
    end loop;

    assert ledr = sw report "LEDR does not show SW" severity error;

    std.env.stop;
  end process;

end behav;
