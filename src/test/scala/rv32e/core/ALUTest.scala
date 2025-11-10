package rv32e.core

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import rv32e.common._

class ALUTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "ALU"

  it should "perform ADD operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.ADD)
      dut.io.a.poke(10.U)
      dut.io.b.poke(20.U)
      dut.clock.step()
      dut.io.result.expect(30.U)
    }
  }

  it should "perform SUB operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.SUB)
      dut.io.a.poke(50.U)
      dut.io.b.poke(20.U)
      dut.clock.step()
      dut.io.result.expect(30.U)
    }
  }

  it should "perform AND operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.AND)
      dut.io.a.poke(0xFF.U)
      dut.io.b.poke(0x0F.U)
      dut.clock.step()
      dut.io.result.expect(0x0F.U)
    }
  }

  it should "perform OR operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.OR)
      dut.io.a.poke(0xF0.U)
      dut.io.b.poke(0x0F.U)
      dut.clock.step()
      dut.io.result.expect(0xFF.U)
    }
  }

  it should "perform XOR operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.XOR)
      dut.io.a.poke(0xFF.U)
      dut.io.b.poke(0x0F.U)
      dut.clock.step()
      dut.io.result.expect(0xF0.U)
    }
  }

  it should "perform SLT operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.SLT)
      dut.io.a.poke((-10).S(32.W).asUInt)
      dut.io.b.poke(20.U)
      dut.clock.step()
      dut.io.result.expect(1.U)
    }
  }

  it should "perform SLTU operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.SLTU)
      dut.io.a.poke(10.U)
      dut.io.b.poke(20.U)
      dut.clock.step()
      dut.io.result.expect(1.U)
    }
  }

  it should "perform SLL operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.SLL)
      dut.io.a.poke(1.U)
      dut.io.b.poke(4.U)
      dut.clock.step()
      dut.io.result.expect(16.U)
    }
  }

  it should "perform SRL operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.SRL)
      dut.io.a.poke(16.U)
      dut.io.b.poke(2.U)
      dut.clock.step()
      dut.io.result.expect(4.U)
    }
  }

  it should "perform SRA operation" in {
    test(new ALU) { dut =>
      dut.io.op.poke(AluOp.SRA)
      dut.io.a.poke(0x80000000L.U)  // -2147483648
      dut.io.b.poke(1.U)
      dut.clock.step()
      dut.io.result.expect(0xC0000000L.U)
    }
  }
}
