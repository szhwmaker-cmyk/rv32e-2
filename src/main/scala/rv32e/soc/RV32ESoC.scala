package rv32e.soc

import chisel3._
import chisel3.util._
import rv32e.common._
import rv32e.core._
import rv32e.peripheral._

// RV32E SoC 顶层模块
class RV32ESoC(config: SoCConfig = DefaultConfig()) extends Module {
  val io = IO(new Bundle {
    // 外部接口
    val uart = new UartIO
    val gpio = new GpioIO(config.gpioWidth)
    val spi = new SpiIO
    val i2c = new I2cIO
    val flash_spi = new SpiIO
  })

  // ===== 实例化核心和外设 =====
  val core = Module(new RV32ECore(config))
  val crossbar = Module(new WishboneCrossbar(config))
  val ram = Module(new SRAM(config.ramSize))
  val uart = Module(new UART(config.getBaudDivisor))
  val gpio = Module(new GPIO(config.gpioWidth))
  val spiMaster = Module(new SPIMaster)
  val i2cMaster = Module(new I2CMaster)
  val spiFlash = Module(new SPIFlash)

  // ===== 连接核心到Crossbar =====
  crossbar.io.master <> core.io.imem

  // 数据总线通过仲裁器（简化：直接连接，因为指令和数据访问不会同时发生）
  // 在实际实现中，应该添加仲裁逻辑
  when(core.io.dmem.cyc && core.io.dmem.stb) {
    crossbar.io.master.adr := core.io.dmem.adr
    crossbar.io.master.dat_w := core.io.dmem.dat_w
    crossbar.io.master.we := core.io.dmem.we
    crossbar.io.master.sel := core.io.dmem.sel
    crossbar.io.master.stb := core.io.dmem.stb
    crossbar.io.master.cyc := core.io.dmem.cyc
    core.io.dmem.dat_r := crossbar.io.master.dat_r
    core.io.dmem.ack := crossbar.io.master.ack
    core.io.dmem.err := crossbar.io.master.err
  }.otherwise {
    core.io.dmem.dat_r := 0.U
    core.io.dmem.ack := false.B
    core.io.dmem.err := false.B
  }

  // ===== 连接Crossbar到各个外设 =====

  // SRAM
  ram.io.wb.adr := crossbar.io.ram.adr
  ram.io.wb.dat_w := crossbar.io.ram.dat_w
  ram.io.wb.we := crossbar.io.ram.we
  ram.io.wb.sel := crossbar.io.ram.sel
  ram.io.wb.stb := crossbar.io.ram.stb
  ram.io.wb.cyc := crossbar.io.ram.cyc
  crossbar.io.ram.dat_r := ram.io.wb.dat_r
  crossbar.io.ram.ack := ram.io.wb.ack
  crossbar.io.ram.err := ram.io.wb.err

  // UART
  uart.io.wb.adr := crossbar.io.uart.adr
  uart.io.wb.dat_w := crossbar.io.uart.dat_w
  uart.io.wb.we := crossbar.io.uart.we
  uart.io.wb.sel := crossbar.io.uart.sel
  uart.io.wb.stb := crossbar.io.uart.stb
  uart.io.wb.cyc := crossbar.io.uart.cyc
  crossbar.io.uart.dat_r := uart.io.wb.dat_r
  crossbar.io.uart.ack := uart.io.wb.ack
  crossbar.io.uart.err := uart.io.wb.err
  io.uart <> uart.io.uart

  // GPIO
  gpio.io.wb.adr := crossbar.io.gpio.adr
  gpio.io.wb.dat_w := crossbar.io.gpio.dat_w
  gpio.io.wb.we := crossbar.io.gpio.we
  gpio.io.wb.sel := crossbar.io.gpio.sel
  gpio.io.wb.stb := crossbar.io.gpio.stb
  gpio.io.wb.cyc := crossbar.io.gpio.cyc
  crossbar.io.gpio.dat_r := gpio.io.wb.dat_r
  crossbar.io.gpio.ack := gpio.io.wb.ack
  crossbar.io.gpio.err := gpio.io.wb.err
  io.gpio <> gpio.io.gpio

  // SPI Master
  spiMaster.io.wb.adr := crossbar.io.spi.adr
  spiMaster.io.wb.dat_w := crossbar.io.spi.dat_w
  spiMaster.io.wb.we := crossbar.io.spi.we
  spiMaster.io.wb.sel := crossbar.io.spi.sel
  spiMaster.io.wb.stb := crossbar.io.spi.stb
  spiMaster.io.wb.cyc := crossbar.io.spi.cyc
  crossbar.io.spi.dat_r := spiMaster.io.wb.dat_r
  crossbar.io.spi.ack := spiMaster.io.wb.ack
  crossbar.io.spi.err := spiMaster.io.wb.err
  io.spi <> spiMaster.io.spi

  // I2C Master
  i2cMaster.io.wb.adr := crossbar.io.i2c.adr
  i2cMaster.io.wb.dat_w := crossbar.io.i2c.dat_w
  i2cMaster.io.wb.we := crossbar.io.i2c.we
  i2cMaster.io.wb.sel := crossbar.io.i2c.sel
  i2cMaster.io.wb.stb := crossbar.io.i2c.stb
  i2cMaster.io.wb.cyc := crossbar.io.i2c.cyc
  crossbar.io.i2c.dat_r := i2cMaster.io.wb.dat_r
  crossbar.io.i2c.ack := i2cMaster.io.wb.ack
  crossbar.io.i2c.err := i2cMaster.io.wb.err
  io.i2c <> i2cMaster.io.i2c

  // SPI Flash
  spiFlash.io.wb.adr := crossbar.io.flash.adr
  spiFlash.io.wb.dat_w := crossbar.io.flash.dat_w
  spiFlash.io.wb.we := crossbar.io.flash.we
  spiFlash.io.wb.sel := crossbar.io.flash.sel
  spiFlash.io.wb.stb := crossbar.io.flash.stb
  spiFlash.io.wb.cyc := crossbar.io.flash.cyc
  crossbar.io.flash.dat_r := spiFlash.io.wb.dat_r
  crossbar.io.flash.ack := spiFlash.io.wb.ack
  crossbar.io.flash.err := spiFlash.io.wb.err
  io.flash_spi <> spiFlash.io.spi
}
