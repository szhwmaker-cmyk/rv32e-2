package rv32e.peripheral

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class SPIFlashTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "SPIFlash"

  it should "configure registers" in {
    test(new SPIFlash) { dut =>
      dut.io.spi.miso.poke(false.B)

      // 写DIV寄存器
      dut.io.wb.adr.poke(4.U)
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

  it should "write address register" in {
    test(new SPIFlash) { dut =>
      dut.io.spi.miso.poke(false.B)

      // 写ADDR寄存器
      dut.io.wb.adr.poke(8.U)
      dut.io.wb.dat_w.poke(0x1000.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // 读回ADDR寄存器
      dut.io.wb.we.poke(false.B)
      dut.clock.step()
      dut.io.wb.dat_r.expect(0x1000.U)
    }
  }

  it should "check initial status" in {
    test(new SPIFlash) { dut =>
      dut.io.spi.miso.poke(false.B)

      // 读CTRL寄存器
      dut.io.wb.adr.poke(0.U)
      dut.io.wb.we.poke(false.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // busy应该为0
      val status = dut.io.wb.dat_r.peekInt()
      assert((status & 0x1) == 0, "Flash should not be busy initially")
    }
  }

  it should "assert CS correctly" in {
    test(new SPIFlash) { dut =>
      dut.io.spi.miso.poke(false.B)
      dut.clock.step()

      // 空闲时CS应该全高
      dut.io.spi.cs.expect(0xF.U)
    }
  }
}
