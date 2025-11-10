package rv32e.core

import chisel3._
import chisel3.util._
import rv32e.common._

// 分支比较单元
class BranchComp extends Module {
  val io = IO(new Bundle {
    val branch_type = Input(BranchType())
    val rs1_data = Input(UInt(32.W))
    val rs2_data = Input(UInt(32.W))
    val taken = Output(Bool())
  })

  // 默认不跳转
  io.taken := false.B

  // 分支判断
  switch(io.branch_type) {
    is(BranchType.BEQ) {
      io.taken := io.rs1_data === io.rs2_data
    }
    is(BranchType.BNE) {
      io.taken := io.rs1_data =/= io.rs2_data
    }
    is(BranchType.BLT) {
      io.taken := io.rs1_data.asSInt < io.rs2_data.asSInt
    }
    is(BranchType.BGE) {
      io.taken := io.rs1_data.asSInt >= io.rs2_data.asSInt
    }
    is(BranchType.BLTU) {
      io.taken := io.rs1_data < io.rs2_data
    }
    is(BranchType.BGEU) {
      io.taken := io.rs1_data >= io.rs2_data
    }
  }
}
