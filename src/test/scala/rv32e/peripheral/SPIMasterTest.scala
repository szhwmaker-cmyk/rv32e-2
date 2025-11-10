package rv32e.peripheral

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import rv32e.common._

class SPIMasterTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "SPIMaster"

  it should "configure registers" in {
    test(new SPIMaster) { dut =>
      dut.io.spi.miso.poke(false.B)

      // 写DIV寄存器
      dut.io.wb.adr.poke(SpiRegs.DIV.U)
      dut.io.wb.dat_w.poke(8.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()
      dut.io.wb.ack.expect(true.B)

      // 读回DIV寄存器
      dut.io.wb.we.poke(false.B)
      dut.clock.step()
      dut.io.wb.dat_r.expect(8.U)
    }
  }

  it should "set chip select" in {
    test(new SPIMaster) { dut =>
      dut.io.spi.miso.poke(false.B)

      // 写CS寄存器
      dut.io.wb.adr.poke(SpiRegs.CS.U)
      dut.io.wb.dat_w.poke(0xE.U)  // CS0=0, 其他=1
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      dut.io.spi.cs.expect(0xE.U)
    }
  }

  it should "transfer data" in {
    test(new SPIMaster) { dut =>
      dut.io.spi.miso.poke(false.B)

      // 写数据
      dut.io.wb.adr.poke(SpiRegs.DATA.U)
      dut.io.wb.dat_w.poke(0xA5.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // 启动传输
      dut.io.wb.adr.poke(SpiRegs.CTRL.U)
      dut.io.wb.dat_w.poke(1.U)  // start=1
      dut.clock.step()

      // 等待传输
      dut.io.wb.stb.poke(false.B)
      dut.io.wb.cyc.poke(false.B)

      // 检查busy状态
      dut.io.wb.adr.poke(SpiRegs.CTRL.U)
      dut.io.wb.we.poke(false.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step(5)

      // 等待完成
      dut.io.wb.stb.poke(false.B)
      dut.clock.step(200)
    }
  }
}
