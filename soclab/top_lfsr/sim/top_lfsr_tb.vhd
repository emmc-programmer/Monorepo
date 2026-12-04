-- SPDX-FileCopyrightText: 2026 Friedrich Beckmann
-- SPDX-License-Identifier: CERN-OHL-S-2.0

library ieee;
use ieee.std_logic_1164.all;

entity top_lfsr_tb is
end top_lfsr_tb;

architecture behav of top_lfsr_tb is

  signal clk  : std_logic := '0';
  signal key  : std_logic_vector(3 downto 0) := (others => '1');
  signal sw   : std_logic_vector(9 downto 0) := (others => '0');
  signal hex0 : std_logic_vector(6 downto 0);
  signal exp  : std_logic_vector(7 downto 0);
  signal ledr : std_logic_vector(9 downto 0);
  signal ledg : std_logic_vector(3 downto 0);

begin

  uut : entity work.top_lfsr port map (
    CLOCK_50 => clk,
    KEY      => key,
    SW       => sw,
    HEX0     => hex0,
    EXP      => exp,
    LEDR     => ledr,
    LEDG     => ledg
  );

  -- 50 MHz clock: 20 ns period
  clk <= not clk after 10 ns;

  stim : process
  begin
    -- Assert reset: KEY(0)='0' (active low), enable off: KEY(1)='0'
    key <= "1100";
    wait for 100 ns;

    -- Release reset
    key(0) <= '1';
    wait for 200 ns;

    -- Enable LFSR
    key(1) <= '1';
    wait for 2000 ns;

    -- Disable LFSR
    key(1) <= '0';
    wait for 100 ns;

    std.env.stop;
  end process;

end behav;
