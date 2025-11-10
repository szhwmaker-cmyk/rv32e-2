package rv32e.core

import chisel3._
import chisel3.util._
import rv32e.common._

// IF/ID 流水线寄存器
class IF_ID_Reg extends Bundle {
  val pc = UInt(32.W)
  val instr = UInt(32.W)
  val valid = Bool()
}

// ID/EX 流水线寄存器
class ID_EX_Reg extends Bundle {
  val pc = UInt(32.W)
  val rs1_data = UInt(32.W)
  val rs2_data = UInt(32.W)
  val imm = UInt(32.W)
  val rs1_addr = UInt(4.W)
  val rs2_addr = UInt(4.W)
  val rd_addr = UInt(4.W)
  val ctrl = new ControlSignals
  val valid = Bool()
}

// EX/MEM 流水线寄存器
class EX_MEM_Reg extends Bundle {
  val pc = UInt(32.W)
  val alu_result = UInt(32.W)
  val rs2_data = UInt(32.W)
  val rd_addr = UInt(4.W)
  val ctrl = new ControlSignals
  val valid = Bool()
}

// MEM/WB 流水线寄存器
class MEM_WB_Reg extends Bundle {
  val pc = UInt(32.W)
  val alu_result = UInt(32.W)
  val mem_data = UInt(32.W)
  val rd_addr = UInt(4.W)
  val ctrl = new ControlSignals
  val valid = Bool()
}

// 转发控制信号
class ForwardControl extends Bundle {
  val forward_a = UInt(2.W)  // 00: no forward, 01: from EX/MEM, 10: from MEM/WB
  val forward_b = UInt(2.W)
}
