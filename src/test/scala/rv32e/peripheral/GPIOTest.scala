package rv32e.peripheral

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import rv32e.common._

class GPIOTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "GPIO"

  it should "read input pins" in {
    test(new GPIO(32)) { dut =>
      // 设置输入值
      dut.io.gpio.pin_in.poke(0x12345678L.U)

      // 读DATA_IN寄存器
      dut.io.wb.adr.poke(GpioRegs.DATA_IN.U)
      dut.io.wb.we.poke(false.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      dut.io.wb.ack.expect(true.B)
      dut.io.wb.dat_r.expect(0x12345678L.U)
    }
  }

  it should "write output pins" in {
    test(new GPIO(32)) { dut =>
      // 写DATA_OUT寄存器
      dut.io.wb.adr.poke(GpioRegs.DATA_OUT.U)
      dut.io.wb.dat_w.poke(0xABCDEF00L.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      dut.io.wb.ack.expect(true.B)
      dut.io.gpio.pin_out.expect(0xABCDEF00L.U)
    }
  }

  it should "control output enable" in {
    test(new GPIO(32)) { dut =>
      // 设置方向为输出
      dut.io.wb.adr.poke(GpioRegs.DIR.U)
      dut.io.wb.dat_w.poke(0xFFFF.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // 使能输出
      dut.io.wb.adr.poke(GpioRegs.OE.U)
      dut.io.wb.dat_w.poke(0xFF00.U)
      dut.clock.step()

      dut.io.gpio.pin_oe.expect(0xFF00.U)
    }
  }

  it should "support read-write-read sequence" in {
    test(new GPIO(32)) { dut =>
      // 写
      dut.io.wb.adr.poke(GpioRegs.DATA_OUT.U)
      dut.io.wb.dat_w.poke(0x5555AAAAL.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // 读回
      dut.io.wb.we.poke(false.B)
      dut.clock.step()
      dut.io.wb.dat_r.expect(0x5555AAAAL.U)
    }
  }
}
