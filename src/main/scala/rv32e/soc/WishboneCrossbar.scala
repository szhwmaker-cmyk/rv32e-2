package rv32e.soc

import chisel3._
import chisel3.util._
import rv32e.common._

// Wishbone Crossbar - 单主多从互联
class WishboneCrossbar(config: SoCConfig = DefaultConfig()) extends Module {
  val io = IO(new Bundle {
    // Master端口（来自处理器）
    val master = Flipped(new WishboneMaster(32, 32))

    // Slave端口（连接到各个外设）
    val flash = new WishboneMaster(32, 32)
    val ram = new WishboneMaster(32, 32)
    val uart = new WishboneMaster(32, 32)
    val gpio = new WishboneMaster(32, 32)
    val spi = new WishboneMaster(32, 32)
    val i2c = new WishboneMaster(32, 32)
  })

  // 地址译码
  val sel_flash = config.isFlashAddr(io.master.adr)
  val sel_ram = config.isRamAddr(io.master.adr)
  val sel_uart = config.isUartAddr(io.master.adr)
  val sel_gpio = config.isGpioAddr(io.master.adr)
  val sel_spi = config.isSpiAddr(io.master.adr)
  val sel_i2c = config.isI2cAddr(io.master.adr)

  // 默认所有slave端口为无效
  val slaves = Seq(io.flash, io.ram, io.uart, io.gpio, io.spi, io.i2c)
  slaves.foreach { slave =>
    slave.adr := 0.U
    slave.dat_w := 0.U
    slave.we := false.B
    slave.sel := 0.U
    slave.stb := false.B
    slave.cyc := false.B
  }

  // 默认master返回值
  io.master.dat_r := 0.U
  io.master.ack := false.B
  io.master.err := false.B

  // 根据地址译码结果路由请求
  when(io.master.cyc && io.master.stb) {
    when(sel_flash) {
      io.flash.adr := io.master.adr
      io.flash.dat_w := io.master.dat_w
      io.flash.we := io.master.we
      io.flash.sel := io.master.sel
      io.flash.stb := io.master.stb
      io.flash.cyc := io.master.cyc
      io.master.dat_r := io.flash.dat_r
      io.master.ack := io.flash.ack
      io.master.err := io.flash.err
    }.elsewhen(sel_ram) {
      io.ram.adr := io.master.adr
      io.ram.dat_w := io.master.dat_w
      io.ram.we := io.master.we
      io.ram.sel := io.master.sel
      io.ram.stb := io.master.stb
      io.ram.cyc := io.master.cyc
      io.master.dat_r := io.ram.dat_r
      io.master.ack := io.ram.ack
      io.master.err := io.ram.err
    }.elsewhen(sel_uart) {
      io.uart.adr := io.master.adr
      io.uart.dat_w := io.master.dat_w
      io.uart.we := io.master.we
      io.uart.sel := io.master.sel
      io.uart.stb := io.master.stb
      io.uart.cyc := io.master.cyc
      io.master.dat_r := io.uart.dat_r
      io.master.ack := io.uart.ack
      io.master.err := io.uart.err
    }.elsewhen(sel_gpio) {
      io.gpio.adr := io.master.adr
      io.gpio.dat_w := io.master.dat_w
      io.gpio.we := io.master.we
      io.gpio.sel := io.master.sel
      io.gpio.stb := io.master.stb
      io.gpio.cyc := io.master.cyc
      io.master.dat_r := io.gpio.dat_r
      io.master.ack := io.gpio.ack
      io.master.err := io.gpio.err
    }.elsewhen(sel_spi) {
      io.spi.adr := io.master.adr
      io.spi.dat_w := io.master.dat_w
      io.spi.we := io.master.we
      io.spi.sel := io.master.sel
      io.spi.stb := io.master.stb
      io.spi.cyc := io.master.cyc
      io.master.dat_r := io.spi.dat_r
      io.master.ack := io.spi.ack
      io.master.err := io.spi.err
    }.elsewhen(sel_i2c) {
      io.i2c.adr := io.master.adr
      io.i2c.dat_w := io.master.dat_w
      io.i2c.we := io.master.we
      io.i2c.sel := io.master.sel
      io.i2c.stb := io.master.stb
      io.i2c.cyc := io.master.cyc
      io.master.dat_r := io.i2c.dat_r
      io.master.ack := io.i2c.ack
      io.master.err := io.i2c.err
    }.otherwise {
      // 地址错误
      io.master.dat_r := 0.U
      io.master.ack := true.B
      io.master.err := true.B
    }
  }
}
