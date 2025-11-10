package rv32e.core

import chisel3._
import chisel3.util._
import rv32e.common._

// 立即数生成器
class ImmGen extends Module {
  val io = IO(new Bundle {
    val instr = Input(UInt(32.W))
    val instr_type = Input(InstrType())
    val imm = Output(UInt(32.W))
  })

  // 默认输出
  io.imm := 0.U

  // 根据指令类型生成立即数
  switch(io.instr_type) {
    is(InstrType.I) {
      // I型: imm[11:0] = inst[31:20]
      io.imm := Cat(Fill(20, io.instr(31)), io.instr(31, 20))
    }
    is(InstrType.S) {
      // S型: imm[11:0] = {inst[31:25], inst[11:7]}
      io.imm := Cat(Fill(20, io.instr(31)), io.instr(31, 25), io.instr(11, 7))
    }
    is(InstrType.B) {
      // B型: imm[12:0] = {inst[31], inst[7], inst[30:25], inst[11:8], 0}
      io.imm := Cat(Fill(19, io.instr(31)), io.instr(31), io.instr(7),
                    io.instr(30, 25), io.instr(11, 8), 0.U(1.W))
    }
    is(InstrType.U) {
      // U型: imm[31:12] = inst[31:12]
      io.imm := Cat(io.instr(31, 12), 0.U(12.W))
    }
    is(InstrType.J) {
      // J型: imm[20:0] = {inst[31], inst[19:12], inst[20], inst[30:21], 0}
      io.imm := Cat(Fill(11, io.instr(31)), io.instr(31), io.instr(19, 12),
                    io.instr(20), io.instr(30, 21), 0.U(1.W))
    }
  }
}
