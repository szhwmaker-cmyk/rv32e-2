package rv32e.peripheral

import chisel3._
import chisel3.util._
import rv32e.common._

// I2C 外部接口
class I2cIO extends Bundle {
  val scl_out = Output(Bool())
  val scl_in = Input(Bool())
  val sda_out = Output(Bool())
  val sda_in = Input(Bool())
}

// I2C Master 控制器（简化实现）
class I2CMaster extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
    val i2c = new I2cIO
  })

  // 状态机
  object State extends ChiselEnum {
    val sIdle, sStart, sAddr, sWrite, sRead, sAck, sStop = Value
  }

  // 寄存器定义
  val state = RegInit(State.sIdle)
  val ctrlReg = RegInit(0.U(32.W))
  val statusReg = RegInit(0.U(32.W))
  val dataReg = RegInit(0.U(8.W))
  val addrReg = RegInit(0.U(8.W))
  val divReg = RegInit(100.U(16.W))  // 默认分频100

  val start = ctrlReg(0)
  val stop = ctrlReg(1)
  val read = ctrlReg(2)
  val write = ctrlReg(3)
  val busy = state =/= State.sIdle

  val bitCnt = RegInit(0.U(4.W))
  val clkCnt = RegInit(0.U(16.W))
  val shiftReg = RegInit(0.U(8.W))

  val sclReg = RegInit(true.B)
  val sdaReg = RegInit(true.B)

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
        is(I2cRegs.CTRL.U) {
          ctrlReg := io.wb.dat_w
          when(io.wb.dat_w(0) && state === State.sIdle) {
            state := State.sStart
          }
        }
        is(I2cRegs.DATA.U) {
          dataReg := io.wb.dat_w(7, 0)
        }
        is(I2cRegs.ADDR.U) {
          addrReg := io.wb.dat_w(7, 0)
        }
        is(I2cRegs.DIV.U) {
          divReg := io.wb.dat_w(15, 0)
        }
      }
    }.otherwise {
      // 读操作
      switch(addr) {
        is(I2cRegs.CTRL.U) {
          io.wb.dat_r := ctrlReg
        }
        is(I2cRegs.STATUS.U) {
          io.wb.dat_r := Cat(0.U(31.W), busy)
        }
        is(I2cRegs.DATA.U) {
          io.wb.dat_r := Cat(0.U(24.W), dataReg)
        }
        is(I2cRegs.ADDR.U) {
          io.wb.dat_r := Cat(0.U(24.W), addrReg)
        }
        is(I2cRegs.DIV.U) {
          io.wb.dat_r := Cat(0.U(16.W), divReg)
        }
      }
    }
  }

  // I2C传输状态机（简化实现）
  switch(state) {
    is(State.sIdle) {
      sclReg := true.B
      sdaReg := true.B
      ctrlReg := ctrlReg & ~0xF.U  // 清除控制位
    }
    is(State.sStart) {
      // START条件: SDA从高到低，SCL保持高
      when(clkCnt === 0.U) {
        sclReg := true.B
        sdaReg := true.B
      }.elsewhen(clkCnt === (divReg >> 1)) {
        sdaReg := false.B
      }.elsewhen(clkCnt === divReg) {
        sclReg := false.B
        clkCnt := 0.U
        when(write) {
          state := State.sWrite
          shiftReg := dataReg
          bitCnt := 0.U
        }.elsewhen(read) {
          state := State.sRead
          bitCnt := 0.U
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sWrite) {
      when(clkCnt === 0.U) {
        sdaReg := shiftReg(7)
        sclReg := false.B
      }.elsewhen(clkCnt === (divReg >> 1)) {
        sclReg := true.B
      }.elsewhen(clkCnt === divReg) {
        sclReg := false.B
        shiftReg := shiftReg << 1
        bitCnt := bitCnt + 1.U
        clkCnt := 0.U

        when(bitCnt === 7.U) {
          state := State.sAck
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sRead) {
      when(clkCnt === 0.U) {
        sdaReg := true.B  // 释放SDA
        sclReg := false.B
      }.elsewhen(clkCnt === (divReg >> 1)) {
        sclReg := true.B
        shiftReg := Cat(shiftReg(6, 0), io.i2c.sda_in)
      }.elsewhen(clkCnt === divReg) {
        sclReg := false.B
        bitCnt := bitCnt + 1.U
        clkCnt := 0.U

        when(bitCnt === 7.U) {
          dataReg := shiftReg
          state := State.sAck
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sAck) {
      when(clkCnt === divReg) {
        clkCnt := 0.U
        when(stop) {
          state := State.sStop
        }.otherwise {
          state := State.sIdle
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sStop) {
      // STOP条件: SDA从低到高，SCL保持高
      when(clkCnt === 0.U) {
        sdaReg := false.B
        sclReg := false.B
      }.elsewhen(clkCnt === (divReg >> 1)) {
        sclReg := true.B
      }.elsewhen(clkCnt === divReg) {
        sdaReg := true.B
        state := State.sIdle
        clkCnt := 0.U
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
  }

  // I2C输出
  io.i2c.scl_out := sclReg
  io.i2c.sda_out := sdaReg
}
