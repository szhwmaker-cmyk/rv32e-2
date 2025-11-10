package rv32e.core

import chisel3._
import chisel3.util._

// RV32E 寄存器文件 (16个寄存器: x0-x15)
class RegFile extends Module {
  val io = IO(new Bundle {
    // 读端口1
    val rs1_addr = Input(UInt(4.W))
    val rs1_data = Output(UInt(32.W))

    // 读端口2
    val rs2_addr = Input(UInt(4.W))
    val rs2_data = Output(UInt(32.W))

    // 写端口
    val rd_addr = Input(UInt(4.W))
    val rd_data = Input(UInt(32.W))
    val rd_wen = Input(Bool())
  })

  // 寄存器文件：16个32位寄存器
  val regs = RegInit(VecInit(Seq.fill(16)(0.U(32.W))))

  // 读操作（组合逻辑）
  io.rs1_data := Mux(io.rs1_addr === 0.U, 0.U, regs(io.rs1_addr))
  io.rs2_data := Mux(io.rs2_addr === 0.U, 0.U, regs(io.rs2_addr))

  // 写操作（时序逻辑）
  when(io.rd_wen && io.rd_addr =/= 0.U) {
    regs(io.rd_addr) := io.rd_data
  }
}
