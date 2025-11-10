package rv32e.peripheral

import chisel3._
import chisel3.util._
import rv32e.common._

// GPIO 外部接口
class GpioIO(width: Int = 32) extends Bundle {
  val pin_in = Input(UInt(width.W))
  val pin_out = Output(UInt(width.W))
  val pin_oe = Output(UInt(width.W))  // Output Enable
}

// GPIO 控制器
class GPIO(width: Int = 32) extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
    val gpio = new GpioIO(width)
  })

  // 寄存器定义
  val dataIn = WireDefault(io.gpio.pin_in)
  val dataOut = RegInit(0.U(width.W))
  val dirReg = RegInit(0.U(width.W))   // 0=输入, 1=输出
  val oeReg = RegInit(0.U(width.W))    // 输出使能

  // 默认输出
  io.wb.dat_r := 0.U
  io.wb.ack := false.B
  io.wb.err := false.B

  // Wishbone总线接口
  when(io.wb.cyc && io.wb.stb) {
    io.wb.ack := true.B

    val addr = io.wb.adr(7, 0)
    when(io.wb.we) {
      // 写操作
      switch(addr) {
        is(GpioRegs.DATA_OUT.U) {
          dataOut := io.wb.dat_w
        }
        is(GpioRegs.DIR.U) {
          dirReg := io.wb.dat_w
        }
        is(GpioRegs.OE.U) {
          oeReg := io.wb.dat_w
        }
      }
    }.otherwise {
      // 读操作
      switch(addr) {
        is(GpioRegs.DATA_IN.U) {
          io.wb.dat_r := dataIn
        }
        is(GpioRegs.DATA_OUT.U) {
          io.wb.dat_r := dataOut
        }
        is(GpioRegs.DIR.U) {
          io.wb.dat_r := dirReg
        }
        is(GpioRegs.OE.U) {
          io.wb.dat_r := oeReg
        }
      }
    }
  }

  // GPIO输出
  io.gpio.pin_out := dataOut
  io.gpio.pin_oe := oeReg & dirReg
}
