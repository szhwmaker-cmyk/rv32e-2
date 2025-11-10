package rv32e.peripheral

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import rv32e.common._

class I2CMasterTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "I2CMaster"

  it should "configure registers" in {
    test(new I2CMaster) { dut =>
      dut.io.i2c.scl_in.poke(true.B)
      dut.io.i2c.sda_in.poke(true.B)

      // 写DIV寄存器
      dut.io.wb.adr.poke(I2cRegs.DIV.U)
      dut.io.wb.dat_w.poke(50.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()
      dut.io.wb.ack.expect(true.B)

      // 读回DIV寄存器
      dut.io.wb.we.poke(false.B)
      dut.clock.step()
      dut.io.wb.dat_r.expect(50.U)
    }
  }

  it should "write address register" in {
    test(new I2CMaster) { dut =>
      dut.io.i2c.scl_in.poke(true.B)
      dut.io.i2c.sda_in.poke(true.B)

      // 写ADDR寄存器
      dut.io.wb.adr.poke(I2cRegs.ADDR.U)
      dut.io.wb.dat_w.poke(0xA0.U)
      dut.io.wb.we.poke(true.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // 读回ADDR寄存器
      dut.io.wb.we.poke(false.B)
      dut.clock.step()
      dut.io.wb.dat_r.expect(0xA0.U)
    }
  }

  it should "check status when idle" in {
    test(new I2CMaster) { dut =>
      dut.io.i2c.scl_in.poke(true.B)
      dut.io.i2c.sda_in.poke(true.B)

      // 读STATUS寄存器
      dut.io.wb.adr.poke(I2cRegs.STATUS.U)
      dut.io.wb.we.poke(false.B)
      dut.io.wb.stb.poke(true.B)
      dut.io.wb.cyc.poke(true.B)
      dut.clock.step()

      // busy应该为0
      dut.io.wb.dat_r.expect(0.U)
    }
  }

  it should "assert SCL and SDA lines correctly at idle" in {
    test(new I2CMaster) { dut =>
      dut.io.i2c.scl_in.poke(true.B)
      dut.io.i2c.sda_in.poke(true.B)
      dut.clock.step()

      // 空闲状态，SCL和SDA应该都是高电平
      dut.io.i2c.scl_out.expect(true.B)
      dut.io.i2c.sda_out.expect(true.B)
    }
  }
}
