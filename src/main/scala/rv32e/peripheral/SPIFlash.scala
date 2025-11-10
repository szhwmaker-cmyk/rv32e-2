package rv32e.peripheral

import chisel3._
import chisel3.util._
import rv32e.common._

// SPI Flash 控制器
class SPIFlash extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
    val spi = new SpiIO
  })

  // 状态机
  object State extends ChiselEnum {
    val sIdle, sCmd, sAddr, sDummy, sData, sDone = Value
  }

  // SPI Flash命令
  val CMD_READ = 0x03.U(8.W)
  val CMD_FAST_READ = 0x0B.U(8.W)

  // 寄存器定义
  val state = RegInit(State.sIdle)
  val ctrlReg = RegInit(0.U(32.W))
  val divReg = RegInit(4.U(16.W))
  val addrReg = RegInit(0.U(32.W))
  val dataReg = RegInit(0.U(32.W))
  val cmdReg = RegInit(CMD_FAST_READ)

  val start = ctrlReg(0)
  val busy = state =/= State.sIdle
  val done = ctrlReg(1)

  val bitCnt = RegInit(0.U(6.W))
  val byteCnt = RegInit(0.U(3.W))
  val clkCnt = RegInit(0.U(16.W))
  val shiftReg = RegInit(0.U(32.W))

  val sclkReg = RegInit(false.B)
  val mosiReg = RegInit(false.B)

  // 默认输出
  io.wb.dat_r := 0.U
  io.wb.ack := false.B
  io.wb.err := false.B

  // Wishbone总线接口
  when(io.wb.cyc && io.wb.stb) {
    io.wb.ack := true.B

    val addr = io.wb.adr
    when(io.wb.we) {
      // 写操作（控制寄存器）
      when(addr(15, 12) === 0.U) {
        // 寄存器空间
        val regAddr = addr(7, 0)
        switch(regAddr) {
          is(0.U) {  // CTRL
            ctrlReg := io.wb.dat_w
            when(io.wb.dat_w(0) && state === State.sIdle) {
              state := State.sCmd
              bitCnt := 0.U
              byteCnt := 0.U
              clkCnt := 0.U
              sclkReg := false.B
            }
          }
          is(4.U) {  // DIV
            divReg := io.wb.dat_w(15, 0)
          }
          is(8.U) {  // ADDR
            addrReg := io.wb.dat_w
          }
          is(16.U) {  // CMD
            cmdReg := io.wb.dat_w(7, 0)
          }
        }
      }
    }.otherwise {
      // 读操作
      when(addr(15, 12) === 0.U) {
        // 寄存器空间
        val regAddr = addr(7, 0)
        switch(regAddr) {
          is(0.U) {  // CTRL
            io.wb.dat_r := Cat(0.U(30.W), done, busy)
          }
          is(4.U) {  // DIV
            io.wb.dat_r := Cat(0.U(16.W), divReg)
          }
          is(8.U) {  // ADDR
            io.wb.dat_r := addrReg
          }
          is(12.U) {  // DATA
            io.wb.dat_r := dataReg
          }
          is(16.U) {  // CMD
            io.wb.dat_r := Cat(0.U(24.W), cmdReg)
          }
        }
      }.otherwise {
        // Flash存储空间映射读取（简化：直接返回地址作为数据）
        io.wb.dat_r := addr
      }
    }
  }

  // SPI Flash读取状态机
  switch(state) {
    is(State.sIdle) {
      sclkReg := false.B
      mosiReg := false.B
      ctrlReg := ctrlReg & ~1.U  // 清除start位
    }
    is(State.sCmd) {
      // 发送命令字节
      when(clkCnt === divReg) {
        clkCnt := 0.U
        sclkReg := !sclkReg

        when(!sclkReg) {
          // 下降沿：设置MOSI
          mosiReg := cmdReg(7 - bitCnt(2, 0))
        }.otherwise {
          // 上升沿：移位
          bitCnt := bitCnt + 1.U
          when(bitCnt === 7.U) {
            state := State.sAddr
            bitCnt := 0.U
          }
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sAddr) {
      // 发送24位地址
      when(clkCnt === divReg) {
        clkCnt := 0.U
        sclkReg := !sclkReg

        when(!sclkReg) {
          // 下降沿：设置MOSI
          mosiReg := addrReg(23 - bitCnt)
        }.otherwise {
          // 上升沿：移位
          bitCnt := bitCnt + 1.U
          when(bitCnt === 23.U) {
            bitCnt := 0.U
            when(cmdReg === CMD_FAST_READ) {
              state := State.sDummy
            }.otherwise {
              state := State.sData
            }
          }
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sDummy) {
      // Dummy字节（Fast Read需要）
      when(clkCnt === divReg) {
        clkCnt := 0.U
        sclkReg := !sclkReg

        when(sclkReg) {
          bitCnt := bitCnt + 1.U
          when(bitCnt === 7.U) {
            state := State.sData
            bitCnt := 0.U
          }
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sData) {
      // 读取4字节数据
      when(clkCnt === divReg) {
        clkCnt := 0.U
        sclkReg := !sclkReg

        when(sclkReg) {
          // 上升沿：采样MISO
          shiftReg := Cat(shiftReg(30, 0), io.spi.miso)
          bitCnt := bitCnt + 1.U

          when(bitCnt(2, 0) === 7.U) {
            byteCnt := byteCnt + 1.U
            when(byteCnt === 3.U) {
              state := State.sDone
              dataReg := Cat(shiftReg(30, 0), io.spi.miso)
            }
          }
        }
      }.otherwise {
        clkCnt := clkCnt + 1.U
      }
    }
    is(State.sDone) {
      state := State.sIdle
      ctrlReg := ctrlReg | 2.U  // 设置done位
    }
  }

  // SPI输出
  io.spi.sclk := sclkReg
  io.spi.mosi := mosiReg
  io.spi.cs := Mux(busy, "b1110".U, "b1111".U)  // CS0在传输时为低
}
