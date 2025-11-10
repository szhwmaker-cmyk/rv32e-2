package rv32e.core

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class RegFileTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "RegFile"

  it should "read and write registers" in {
    test(new RegFile) { dut =>
      // x0应该始终为0
      dut.io.rs1_addr.poke(0.U)
      dut.io.rs1_data.expect(0.U)

      // 写入x1
      dut.io.rd_addr.poke(1.U)
      dut.io.rd_data.poke(0x12345678L.U)
      dut.io.rd_wen.poke(true.B)
      dut.clock.step()

      // 读取x1
      dut.io.rs1_addr.poke(1.U)
      dut.io.rs1_data.expect(0x12345678L.U)

      // 写入x5
      dut.io.rd_addr.poke(5.U)
      dut.io.rd_data.poke(0xABCDEF00L.U)
      dut.io.rd_wen.poke(true.B)
      dut.clock.step()

      // 同时读取x1和x5
      dut.io.rs1_addr.poke(1.U)
      dut.io.rs2_addr.poke(5.U)
      dut.io.rs1_data.expect(0x12345678L.U)
      dut.io.rs2_data.expect(0xABCDEF00L.U)
    }
  }

  it should "not write to x0" in {
    test(new RegFile) { dut =>
      // 尝试写入x0
      dut.io.rd_addr.poke(0.U)
      dut.io.rd_data.poke(0xFFFFFFFF.U)
      dut.io.rd_wen.poke(true.B)
      dut.clock.step()

      // x0应该仍然为0
      dut.io.rs1_addr.poke(0.U)
      dut.io.rs1_data.expect(0.U)
    }
  }

  it should "support simultaneous read and write" in {
    test(new RegFile) { dut =>
      // 写入x2
      dut.io.rd_addr.poke(2.U)
      dut.io.rd_data.poke(100.U)
      dut.io.rd_wen.poke(true.B)
      dut.clock.step()

      // 同时写入x3和读取x2
      dut.io.rd_addr.poke(3.U)
      dut.io.rd_data.poke(200.U)
      dut.io.rd_wen.poke(true.B)
      dut.io.rs1_addr.poke(2.U)
      dut.io.rs1_data.expect(100.U)
      dut.clock.step()

      // 验证x3已写入
      dut.io.rs2_addr.poke(3.U)
      dut.io.rs2_data.expect(200.U)
    }
  }
}
