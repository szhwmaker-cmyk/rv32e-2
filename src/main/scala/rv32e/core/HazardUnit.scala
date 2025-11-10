package rv32e.core

import chisel3._
import chisel3.util._

// 冒险检测和转发单元
class HazardUnit extends Module {
  val io = IO(new Bundle {
    // 流水线寄存器输入
    val id_ex_reg = Input(new ID_EX_Reg)
    val ex_mem_reg = Input(new EX_MEM_Reg)
    val mem_wb_reg = Input(new MEM_WB_Reg)
    val if_id_reg = Input(new IF_ID_Reg)

    // 当前ID阶段的寄存器地址
    val id_rs1_addr = Input(UInt(4.W))
    val id_rs2_addr = Input(UInt(4.W))

    // 控制信号输出
    val stall_if = Output(Bool())
    val stall_id = Output(Bool())
    val flush_if = Output(Bool())
    val flush_id = Output(Bool())
    val flush_ex = Output(Bool())

    // 转发控制
    val forward_a = Output(UInt(2.W))
    val forward_b = Output(UInt(2.W))
  })

  // 默认无暂停和冲刷
  io.stall_if := false.B
  io.stall_id := false.B
  io.flush_if := false.B
  io.flush_id := false.B
  io.flush_ex := false.B

  // 默认无转发
  io.forward_a := 0.U
  io.forward_b := 0.U

  // LOAD-USE 冒险检测
  val load_use_hazard = io.id_ex_reg.ctrl.mem_read &&
    io.id_ex_reg.valid &&
    ((io.id_ex_reg.rd_addr === io.id_rs1_addr && io.id_rs1_addr =/= 0.U) ||
     (io.id_ex_reg.rd_addr === io.id_rs2_addr && io.id_rs2_addr =/= 0.U))

  when(load_use_hazard) {
    io.stall_if := true.B
    io.stall_id := true.B
    io.flush_ex := true.B
  }

  // EX阶段转发（从EX/MEM）
  when(io.ex_mem_reg.ctrl.reg_write &&
       io.ex_mem_reg.valid &&
       io.ex_mem_reg.rd_addr =/= 0.U) {
    when(io.ex_mem_reg.rd_addr === io.id_ex_reg.rs1_addr) {
      io.forward_a := 1.U
    }
    when(io.ex_mem_reg.rd_addr === io.id_ex_reg.rs2_addr) {
      io.forward_b := 1.U
    }
  }

  // MEM阶段转发（从MEM/WB）
  when(io.mem_wb_reg.ctrl.reg_write &&
       io.mem_wb_reg.valid &&
       io.mem_wb_reg.rd_addr =/= 0.U &&
       !(io.ex_mem_reg.ctrl.reg_write &&
         io.ex_mem_reg.valid &&
         io.ex_mem_reg.rd_addr =/= 0.U &&
         io.ex_mem_reg.rd_addr === io.id_ex_reg.rs1_addr)) {
    when(io.mem_wb_reg.rd_addr === io.id_ex_reg.rs1_addr) {
      io.forward_a := 2.U
    }
  }

  when(io.mem_wb_reg.ctrl.reg_write &&
       io.mem_wb_reg.valid &&
       io.mem_wb_reg.rd_addr =/= 0.U &&
       !(io.ex_mem_reg.ctrl.reg_write &&
         io.ex_mem_reg.valid &&
         io.ex_mem_reg.rd_addr =/= 0.U &&
         io.ex_mem_reg.rd_addr === io.id_ex_reg.rs2_addr)) {
    when(io.mem_wb_reg.rd_addr === io.id_ex_reg.rs2_addr) {
      io.forward_b := 2.U
    }
  }
}
