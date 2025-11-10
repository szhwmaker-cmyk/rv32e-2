package rv32e.peripheral

import chisel3._
import chisel3.util._
import rv32e.common._

// SPI 外部接口
class SpiIO extends Bundle {
  val sclk = Output(Bool())
  val mosi = Output(Bool())
  val miso = Input(Bool())
  val cs = Output(UInt(4.W))  // 支持4个片选
}

// SPI Master 控制器
class SPIMaster extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
    val spi = new SpiIO
  })

  // 状态机
  object State extends ChiselEnum {
    val sIdle, sTransfer, sDone = Value
  }

  // 寄存器定义
  val state = RegInit(State.sIdle)
  val ctrlReg = RegInit(0.U(32.W))
  val divReg = RegInit(4.U(16.W))   // 默认分频4
  val dataReg = RegInit(0.U(8.W))
  val csReg = RegInit(0xF.U(4.W))   // 所有CS默认高电平（未选中）

  val start = ctrlReg(0)
  val busy = state =/= State.sIdle
  val done = state === State.sDone

  val bitCnt = RegInit(0.U(4.W))
  val clkCnt = RegInit(0.U(16.W))
  val shiftReg = RegInit(0.U(8.W))

  val sclkReg = RegInit(false.B)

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
        is(SpiRegs.CTRL.U) {
          ctrlReg := io.wb.dat_w
          when(io.wb.dat_w(0) && state === State.sIdle) {
            state := State.sTransfer
            bitCnt := 0.U
            clkCnt := 0.U
            shiftReg := dataReg
            sclkReg := false.B
          }
        }
        is(SpiRegs.DIV.U) {
          divReg := io.wb.dat_w(15, 0)
        }
        is(SpiRegs.DATA.U) {
          dataReg := io.wb.dat_w(7, 0)
        }
        is(SpiRegs.CS.U) {
          csReg := io.wb.dat_w(3, 0)
        }
      }
    }.otherwise {
      // 读操作
      switch(addr) {
        is(SpiRegs.CTRL.U) {
          io.wb.dat_r := Cat(0.U(30.W), busy, done)
        }
        is(SpiRegs.DIV.U) {
          io.wb.dat_r := Cat(0.U(16.W), divReg)
        }
        is(SpiRegs.DATA.U) {
          io.wb.dat_r := Cat(0.U(24.W), dataReg)
        }
        is(SpiRegs.CS.U) {
          io.wb.dat_r := Cat(0.U(28.W), csReg)
        }
      }
    }
  }

  // SPI传输状态机
  switch(state) {
    is(State.sIdle) {
      sclkReg := false.B
      ctrlReg := ctrlReg & ~1.U  // 清除start位
    }
    is(State.sTransfer) {
      when(clkCnt === divReg) {
        clkCnt := 0.U
        sclkReg := !sclkReg

        when(sclkReg) {
          // 上升沿：采样MISO
          shiftReg := Cat(shiftReg(6, 0), io.spi.miso)
          bitCnt := bitCnt + 1.U

          when(bitCnt === 7.U) {
            state := State.sDone
            dataReg := Cat(shiftReg(6, 0), io.spi.miso)
          }
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sDone) {
      state := State.sIdle
      sclkReg := false.B
    }
  }

  // SPI输出
  io.spi.sclk := sclkReg
  io.spi.mosi := shiftReg(7)
  io.spi.cs := csReg
}
