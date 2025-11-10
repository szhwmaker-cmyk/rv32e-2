package rv32e.peripheral

import chisel3._
import chisel3.util._
import rv32e.common._

// UART 外部接口
class UartIO extends Bundle {
  val tx = Output(Bool())
  val rx = Input(Bool())
}

// UART 控制器
class UART(baudDivisor: Int = 434) extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
    val uart = new UartIO
  })

  // 寄存器定义
  val txData = RegInit(0.U(8.W))
  val rxData = RegInit(0.U(8.W))
  val baudDiv = RegInit(baudDivisor.U(16.W))
  val ctrlReg = RegInit(3.U(32.W))  // tx_en=1, rx_en=1

  val tx_en = ctrlReg(0)
  val rx_en = ctrlReg(1)

  // TX FIFO (简化实现：单个寄存器)
  val txBusy = RegInit(false.B)
  val txBitCnt = RegInit(0.U(4.W))
  val txShiftReg = RegInit(0.U(10.W))  // 1 start + 8 data + 1 stop
  val txBaudCnt = RegInit(0.U(16.W))
  val txFull = txBusy

  // RX 状态机
  val rxBusy = RegInit(false.B)
  val rxBitCnt = RegInit(0.U(4.W))
  val rxShiftReg = RegInit(0.U(8.W))
  val rxBaudCnt = RegInit(0.U(16.W))
  val rxValid = RegInit(false.B)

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
        is(UartRegs.TXDATA.U) {
          when(!txFull) {
            txData := io.wb.dat_w(7, 0)
            txBusy := true.B
            txShiftReg := Cat(1.U(1.W), io.wb.dat_w(7, 0), 0.U(1.W))  // stop, data, start
            txBitCnt := 0.U
            txBaudCnt := 0.U
          }
        }
        is(UartRegs.BAUD.U) {
          baudDiv := io.wb.dat_w(15, 0)
        }
        is(UartRegs.CTRL.U) {
          ctrlReg := io.wb.dat_w
        }
      }
    }.otherwise {
      // 读操作
      switch(addr) {
        is(UartRegs.RXDATA.U) {
          io.wb.dat_r := Cat(0.U(24.W), rxData)
          rxValid := false.B
        }
        is(UartRegs.STATUS.U) {
          io.wb.dat_r := Cat(0.U(29.W), rxValid, !txFull, txFull)
        }
        is(UartRegs.BAUD.U) {
          io.wb.dat_r := Cat(0.U(16.W), baudDiv)
        }
        is(UartRegs.CTRL.U) {
          io.wb.dat_r := ctrlReg
        }
      }
    }
  }

  // TX状态机
  io.uart.tx := 1.U  // 默认为高电平（空闲）
  when(txBusy && tx_en) {
    io.uart.tx := txShiftReg(0)

    when(txBaudCnt === baudDiv) {
      txBaudCnt := 0.U
      txBitCnt := txBitCnt + 1.U
      txShiftReg := txShiftReg >> 1

      when(txBitCnt === 9.U) {  // 发送完成
        txBusy := false.B
      }
    }.otherwise {
      txBaudCnt := txBaudCnt + 1.U
    }
  }

  // RX状态机（简化实现）
  val rxSync = RegNext(RegNext(io.uart.rx))
  when(rx_en) {
    when(!rxBusy) {
      // 检测起始位（下降沿）
      when(rxSync === 0.U) {
        rxBusy := true.B
        rxBitCnt := 0.U
        rxBaudCnt := baudDiv >> 1  // 采样在中点
      }
    }.otherwise {
      when(rxBaudCnt === baudDiv) {
        rxBaudCnt := 0.U

        when(rxBitCnt < 8.U) {
          // 采样数据位
          rxShiftReg := Cat(rxSync, rxShiftReg(7, 1))
          rxBitCnt := rxBitCnt + 1.U
        }.elsewhen(rxBitCnt === 8.U) {
          // 停止位
          rxData := rxShiftReg
          rxValid := true.B
          rxBusy := false.B
        }
      }.otherwise {
        rxBaudCnt := rxBaudCnt + 1.U
      }
    }
  }
}
