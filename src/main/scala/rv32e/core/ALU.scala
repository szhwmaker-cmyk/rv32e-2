package rv32e.core

import chisel3._
import chisel3.util._
import rv32e.common._

// ALU 算术逻辑单元
class ALU extends Module {
  val io = IO(new Bundle {
    val op = Input(AluOp())
    val a = Input(UInt(32.W))
    val b = Input(UInt(32.W))
    val result = Output(UInt(32.W))
  })

  // 默认输出
  io.result := 0.U

  // 执行ALU操作
  switch(io.op) {
    is(AluOp.ADD) {
      io.result := io.a + io.b
    }
    is(AluOp.SUB) {
      io.result := io.a - io.b
    }
    is(AluOp.AND) {
      io.result := io.a & io.b
    }
    is(AluOp.OR) {
      io.result := io.a | io.b
    }
    is(AluOp.XOR) {
      io.result := io.a ^ io.b
    }
    is(AluOp.SLT) {
      io.result := Mux(io.a.asSInt < io.b.asSInt, 1.U, 0.U)
    }
    is(AluOp.SLTU) {
      io.result := Mux(io.a < io.b, 1.U, 0.U)
    }
    is(AluOp.SLL) {
      io.result := io.a << io.b(4, 0)
    }
    is(AluOp.SRL) {
      io.result := io.a >> io.b(4, 0)
    }
    is(AluOp.SRA) {
      io.result := (io.a.asSInt >> io.b(4, 0)).asUInt
    }
    is(AluOp.COPY_A) {
      io.result := io.a
    }
    is(AluOp.COPY_B) {
      io.result := io.b
    }
  }
}
