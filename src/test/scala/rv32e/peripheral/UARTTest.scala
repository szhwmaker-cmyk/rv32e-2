package rv32e.peripheral

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import rv32e.common._

class UARTTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "UART"

  it should "write and read control registers" in {
    test(new UART(434)) { dut =>
      // 写CTRL寄存器
      dut.io.wb.adr.poke(UartRegs.CTRL.U)
      dut.io.wb.dat_w.poke(0x03.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()
      dut.io.wb.ack.expect(true.B)

      // 读CTRL寄存器
      dut.io.wb.we.poke(false.B)
      dut.io.wb.adr.poke(UartRegs.CTRL.U)
      dut.clock.step()
      dut.io.wb.dat_r.expect(0x03.U)
    }
  }

  it should "transmit data" in {
    test(new UART(10)) { dut =>  // 小的波特率分频便于测试
      dut.io.uart.rx.poke(true.B)

      // 写数据到TXDATA
      dut.io.wb.adr.poke(UartRegs.TXDATA.U)
      dut.io.wb.dat_w.poke(0x55.U)  // 01010101
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // 等待传输
      dut.io.wb.stb.poke(false.B)
      dut.io.wb.cyc.poke(false.B)

      // 检查起始位
      dut.clock.step(5)
      dut.io.uart.tx.expect(false.B)  // 起始位为0

      // 等待数据位
      dut.clock.step(300)  // 等待传输完成
    }
  }

  it should "check status register" in {
    test(new UART(434)) { dut =>
      dut.io.uart.rx.poke(true.B)

      // 读STATUS寄存器
      dut.io.wb.adr.poke(UartRegs.STATUS.U)
      dut.io.wb.we.poke(false.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // TX应该不满（位1应该为1）
      val status = dut.io.wb.dat_r.peekInt()
      assert((status & 0x2) != 0, "TX should not be full")
    }
  }
}
