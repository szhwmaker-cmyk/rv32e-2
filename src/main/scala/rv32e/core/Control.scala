package rv32e.core

import chisel3._
import chisel3.util._
import rv32e.common._

// 控制信号Bundle
class ControlSignals extends Bundle {
  val reg_write = Bool()         // 寄存器写使能
  val mem_read = Bool()          // 内存读使能
  val mem_write = Bool()         // 内存写使能
  val branch = Bool()            // 是否为分支指令
  val jump = Bool()              // 是否为跳转指令
  val alu_src = Bool()           // ALU第二操作数来源 (0=rs2, 1=imm)
  val alu_op = AluOp()           // ALU操作
  val branch_type = BranchType() // 分支类型
  val mem_type = MemAccessType() // 内存访问类型
  val wb_sel = WbSel()           // 写回数据源选择
  val instr_type = InstrType()   // 指令类型
}

// 控制单元
class Control extends Module {
  val io = IO(new Bundle {
    val instr = Input(UInt(32.W))
    val ctrl = Output(new ControlSignals)
  })

  // 提取指令字段
  val opcode = io.instr(6, 0)
  val funct3 = io.instr(14, 12)
  val funct7 = io.instr(31, 25)

  // 默认控制信号
  io.ctrl.reg_write := false.B
  io.ctrl.mem_read := false.B
  io.ctrl.mem_write := false.B
  io.ctrl.branch := false.B
  io.ctrl.jump := false.B
  io.ctrl.alu_src := false.B
  io.ctrl.alu_op := AluOp.ADD
  io.ctrl.branch_type := BranchType.NONE
  io.ctrl.mem_type := MemAccessType.NONE
  io.ctrl.wb_sel := WbSel.ALU
  io.ctrl.instr_type := InstrType.INVALID

  // 根据opcode译码
  switch(opcode) {
    is(Opcode.LUI) {
      io.ctrl.reg_write := true.B
      io.ctrl.alu_src := true.B
      io.ctrl.alu_op := AluOp.COPY_B
      io.ctrl.wb_sel := WbSel.ALU
      io.ctrl.instr_type := InstrType.U
    }
    is(Opcode.AUIPC) {
      io.ctrl.reg_write := true.B
      io.ctrl.alu_src := true.B
      io.ctrl.alu_op := AluOp.ADD
      io.ctrl.wb_sel := WbSel.ALU
      io.ctrl.instr_type := InstrType.U
    }
    is(Opcode.JAL) {
      io.ctrl.reg_write := true.B
      io.ctrl.jump := true.B
      io.ctrl.wb_sel := WbSel.PC4
      io.ctrl.instr_type := InstrType.J
    }
    is(Opcode.JALR) {
      io.ctrl.reg_write := true.B
      io.ctrl.jump := true.B
      io.ctrl.alu_src := true.B
      io.ctrl.wb_sel := WbSel.PC4
      io.ctrl.instr_type := InstrType.I
    }
    is(Opcode.BRANCH) {
      io.ctrl.branch := true.B
      io.ctrl.instr_type := InstrType.B
      // 分支类型
      switch(funct3) {
        is(Funct3.BEQ) { io.ctrl.branch_type := BranchType.BEQ }
        is(Funct3.BNE) { io.ctrl.branch_type := BranchType.BNE }
        is(Funct3.BLT) { io.ctrl.branch_type := BranchType.BLT }
        is(Funct3.BGE) { io.ctrl.branch_type := BranchType.BGE }
        is(Funct3.BLTU) { io.ctrl.branch_type := BranchType.BLTU }
        is(Funct3.BGEU) { io.ctrl.branch_type := BranchType.BGEU }
      }
    }
    is(Opcode.LOAD) {
      io.ctrl.reg_write := true.B
      io.ctrl.mem_read := true.B
      io.ctrl.alu_src := true.B
      io.ctrl.alu_op := AluOp.ADD
      io.ctrl.wb_sel := WbSel.MEM
      io.ctrl.instr_type := InstrType.I
      // Load类型
      switch(funct3) {
        is(Funct3.LB) { io.ctrl.mem_type := MemAccessType.LB }
        is(Funct3.LH) { io.ctrl.mem_type := MemAccessType.LH }
        is(Funct3.LW) { io.ctrl.mem_type := MemAccessType.LW }
        is(Funct3.LBU) { io.ctrl.mem_type := MemAccessType.LBU }
        is(Funct3.LHU) { io.ctrl.mem_type := MemAccessType.LHU }
      }
    }
    is(Opcode.STORE) {
      io.ctrl.mem_write := true.B
      io.ctrl.alu_src := true.B
      io.ctrl.alu_op := AluOp.ADD
      io.ctrl.instr_type := InstrType.S
      // Store类型
      switch(funct3) {
        is(Funct3.SB) { io.ctrl.mem_type := MemAccessType.SB }
        is(Funct3.SH) { io.ctrl.mem_type := MemAccessType.SH }
        is(Funct3.SW) { io.ctrl.mem_type := MemAccessType.SW }
      }
    }
    is(Opcode.OP_IMM) {
      io.ctrl.reg_write := true.B
      io.ctrl.alu_src := true.B
      io.ctrl.wb_sel := WbSel.ALU
      io.ctrl.instr_type := InstrType.I
      // ALU操作
      switch(funct3) {
        is(Funct3.ADD_SUB) { io.ctrl.alu_op := AluOp.ADD }
        is(Funct3.SLT) { io.ctrl.alu_op := AluOp.SLT }
        is(Funct3.SLTU) { io.ctrl.alu_op := AluOp.SLTU }
        is(Funct3.XOR) { io.ctrl.alu_op := AluOp.XOR }
        is(Funct3.OR) { io.ctrl.alu_op := AluOp.OR }
        is(Funct3.AND) { io.ctrl.alu_op := AluOp.AND }
        is(Funct3.SLL) { io.ctrl.alu_op := AluOp.SLL }
        is(Funct3.SRL_SRA) {
          io.ctrl.alu_op := Mux(funct7(5), AluOp.SRA, AluOp.SRL)
        }
      }
    }
    is(Opcode.OP) {
      io.ctrl.reg_write := true.B
      io.ctrl.alu_src := false.B
      io.ctrl.wb_sel := WbSel.ALU
      io.ctrl.instr_type := InstrType.R
      // ALU操作
      switch(funct3) {
        is(Funct3.ADD_SUB) {
          io.ctrl.alu_op := Mux(funct7(5), AluOp.SUB, AluOp.ADD)
        }
        is(Funct3.SLT) { io.ctrl.alu_op := AluOp.SLT }
        is(Funct3.SLTU) { io.ctrl.alu_op := AluOp.SLTU }
        is(Funct3.XOR) { io.ctrl.alu_op := AluOp.XOR }
        is(Funct3.OR) { io.ctrl.alu_op := AluOp.OR }
        is(Funct3.AND) { io.ctrl.alu_op := AluOp.AND }
        is(Funct3.SLL) { io.ctrl.alu_op := AluOp.SLL }
        is(Funct3.SRL_SRA) {
          io.ctrl.alu_op := Mux(funct7(5), AluOp.SRA, AluOp.SRL)
        }
      }
    }
  }
}
