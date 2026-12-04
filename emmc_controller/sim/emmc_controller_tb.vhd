
library ieee;
use ieee.std_logic_1164.all;
use std.env.all;

entity emmc_controller_tb is
end emmc_controller_tb;

architecture sim of emmc_controller_tb is

    signal clk   : std_logic := '0';
    signal reset : std_logic := '1';
    signal start : std_logic := '0';

    signal busy  : std_logic;
    signal done  : std_logic;
    signal cmd   : std_logic;

    -- Command formatter signals
    signal command_index : std_logic_vector(5 downto 0)
                          := (others => '0');

    signal argument : std_logic_vector(31 downto 0)
                     := (others => '0');

    signal command_frame : std_logic_vector(47 downto 0);

begin

    -- ==========================================
    -- DUT: eMMC Controller
    -- ==========================================

    dut : entity work.emmc_controller
        port map (
            io_clk           => clk,
            io_reset         => reset,
            io_start         => start,
            io_busy          => busy,
            io_done          => done,
            io_cmd           => cmd,
            io_commandIndex  => command_index,
            io_argument      => argument,
            io_commandFrame  => command_frame
        );

    -- 10 ns clock
    clk <= not clk after 5 ns;

    -- ==========================================
    -- TEST PROCESS
    -- ==========================================

    stimulus : process

        variable completion_found : boolean := false;

        -- Expected CMD8 frame
        variable expected_frame :
            std_logic_vector(47 downto 0) := x"48000001AA87";

    begin

        report "======================================";
        report "Starting eMMC Controller Test";
        report "======================================";

        -- ======================================
        -- RESET
        -- ======================================

        reset <= '1';
        start <= '0';

        wait for 20 ns;

        reset <= '0';

        -- ======================================
        -- TEST 1: CMD0 FORMATTER
        -- ======================================

        command_index <= "000000";
        argument      <= x"00000000";

        wait for 1 ns;

        assert command_frame = x"400000000095"
            report "ERROR: CMD0 frame incorrect"
            severity failure;

        report "TEST 1 PASSED: CMD0 formatter";

        -- ======================================
        -- TEST 2: CMD8 FORMATTER
        -- ======================================

        command_index <= "001000";
        argument      <= x"000001AA";

        wait for 1 ns;

        assert command_frame = expected_frame
            report "ERROR: CMD8 frame incorrect"
            severity failure;

        report "TEST 2 PASSED: CMD8 formatter";

        -- ======================================
        -- TEST 3: IDLE STATE
        -- ======================================

        wait until rising_edge(clk);
        wait for 1 ns;

        assert busy = '0' and done = '0'
            report "ERROR: Controller did not start in IDLE"
            severity failure;

        report "TEST 3 PASSED: IDLE state";

        -- ======================================
        -- TEST 4: START TRANSMISSION
        -- ======================================

        start <= '1';

        wait until rising_edge(clk);
        wait for 1 ns;

        assert busy = '1'
            report "ERROR: BUSY was not high in INIT"
            severity failure;

        report "TEST 4 PASSED: INIT state entered";

        -- ======================================
        -- TEST 5: VERIFY 48 CMD BITS
        -- ======================================

        report "Starting 48-bit CMD transmission test";

        -- The transmitter presents the first bit
        -- after the initial start/load clock edge.
        -- Sample after each following rising edge.

        for i in 47 downto 0 loop

            wait until rising_edge(clk);
            wait for 1 ns;

            assert cmd = expected_frame(i)
                report "ERROR: CMD mismatch at frame bit "
                       & integer'image(i)
                severity failure;

        end loop;

        report "TEST 5 PASSED: All 48 CMD bits verified";
        report "MSB-first transmission verified";

        -- ======================================
        -- TEST 6: TRANSMISSION COMPLETION
        -- ======================================

        completion_found := false;

        -- Wait for controller DONE state
        for i in 1 to 60 loop

            wait until rising_edge(clk);
            wait for 1 ns;

            if done = '1' then
                completion_found := true;
                exit;
            end if;

        end loop;

        assert completion_found
            report "ERROR: DONE was not asserted"
            severity failure;

        report "TEST 6 PASSED: DONE state";

        -- ======================================
        -- TEST 7: CMD IDLE HIGH
        -- ======================================

        assert cmd = '1'
            report "ERROR: CMD did not return to idle HIGH"
            severity failure;

        report "TEST 7 PASSED: CMD idle HIGH";

        -- ======================================
        -- TEST 8: DONE RETURNS LOW
        -- ======================================

        wait until rising_edge(clk);
        wait for 1 ns;

        assert done = '0'
            report "ERROR: DONE did not return LOW"
            severity failure;

        report "TEST 8 PASSED: DONE returned LOW";

        -- ======================================
        -- TEST 9: NO UNWANTED RESTART
        -- ======================================

        for i in 1 to 3 loop

            wait until rising_edge(clk);
            wait for 1 ns;

            assert busy = '0' and done = '0'
                report "ERROR: Controller restarted unexpectedly"
                severity failure;

        end loop;

        report "TEST 9 PASSED: No unwanted restart";

        -- Release START
        start <= '0';

        wait until rising_edge(clk);
        wait for 1 ns;

        -- ======================================
        -- FINAL RESULT
        -- ======================================

        report "======================================";
        report "ALL TESTS PASSED";
        report "======================================";

        stop;
        wait;

    end process;

end sim;
