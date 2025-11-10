package rv32e.core

import chisel3._
import chisel3.util._
import rv32e.common._

// RV32E 五级流水线处理器核心
class RV32ECore(config: SoCConfig = DefaultConfig()) extends Module {
  val io = IO(new Bundle {
    // 指令存储器接口 (Wishbone Master)
    val imem = new WishboneMaster(32, 32)
    // 数据存储器接口 (Wishbone Master)
    val dmem = new WishboneMaster(32, 32)
  })

  // ===== 模块实例化 =====
  val regFile = Module(new RegFile)
  val alu = Module(new ALU)
  val control = Module(new Control)
  val immGen = Module(new ImmGen)
  val branchComp = Module(new BranchComp)
  val hazardUnit = Module(new HazardUnit)

  // ===== 流水线寄存器 =====
  val if_id = RegInit(0.U.asTypeOf(new IF_ID_Reg))
  val id_ex = RegInit(0.U.asTypeOf(new ID_EX_Reg))
  val ex_mem = RegInit(0.U.asTypeOf(new EX_MEM_Reg))
  val mem_wb = RegInit(0.U.asTypeOf(new MEM_WB_Reg))

  // ===== PC寄存器 =====
  val pc_reg = RegInit(config.flashBase.U(32.W))
  val pc_next = WireDefault(pc_reg + 4.U)

  // ===== IF 阶段（取指） =====
  // 指令存储器访问
  io.imem.adr := pc_reg
  io.imem.dat_w := 0.U
  io.imem.we := false.B
  io.imem.sel := "b1111".U
  io.imem.stb := true.B
  io.imem.cyc := true.B

  val if_instr = io.imem.dat_r
  val if_valid = io.imem.ack

  // ===== ID 阶段（译码） =====
  // 控制单元
  control.io.instr := if_id.instr

  // 立即数生成
  immGen.io.instr := if_id.instr
  immGen.io.instr_type := control.io.ctrl.instr_type

  // 寄存器文件读取
  val rs1_addr = if_id.instr(19, 15)(3, 0)  // RV32E只有4位地址
  val rs2_addr = if_id.instr(24, 20)(3, 0)
  val rd_addr = if_id.instr(11, 7)(3, 0)

  regFile.io.rs1_addr := rs1_addr
  regFile.io.rs2_addr := rs2_addr

  // 冒险检测单元连接
  hazardUnit.io.if_id_reg := if_id
  hazardUnit.io.id_ex_reg := id_ex
  hazardUnit.io.ex_mem_reg := ex_mem
  hazardUnit.io.mem_wb_reg := mem_wb
  hazardUnit.io.id_rs1_addr := rs1_addr
  hazardUnit.io.id_rs2_addr := rs2_addr

  // ===== EX 阶段（执行） =====
  // 转发多路选择器
  val forward_a_data = MuxCase(id_ex.rs1_data, Seq(
    (hazardUnit.io.forward_a === 1.U) -> ex_mem.alu_result,
    (hazardUnit.io.forward_a === 2.U) -> Mux(mem_wb.ctrl.wb_sel === WbSel.MEM,
                                               mem_wb.mem_data, mem_wb.alu_result)
  ))

  val forward_b_data = MuxCase(id_ex.rs2_data, Seq(
    (hazardUnit.io.forward_b === 1.U) -> ex_mem.alu_result,
    (hazardUnit.io.forward_b === 2.U) -> Mux(mem_wb.ctrl.wb_sel === WbSel.MEM,
                                               mem_wb.mem_data, mem_wb.alu_result)
  ))

  // ALU输入选择
  val alu_in_a = Mux(id_ex.ctrl.instr_type === InstrType.U &&
                     id_ex.ctrl.alu_op === AluOp.ADD, id_ex.pc, forward_a_data)
  val alu_in_b = Mux(id_ex.ctrl.alu_src, id_ex.imm, forward_b_data)

  alu.io.op := id_ex.ctrl.alu_op
  alu.io.a := alu_in_a
  alu.io.b := alu_in_b

  // 分支比较
  branchComp.io.branch_type := id_ex.ctrl.branch_type
  branchComp.io.rs1_data := forward_a_data
  branchComp.io.rs2_data := forward_b_data

  // 分支/跳转目标地址
  val branch_target = id_ex.pc + id_ex.imm
  val jump_target = Mux(id_ex.ctrl.instr_type === InstrType.I,
                         (forward_a_data + id_ex.imm) & ~1.U(32.W),  // JALR
                         branch_target)  // JAL

  val take_branch = id_ex.ctrl.branch && branchComp.io.taken
  val take_jump = id_ex.ctrl.jump

  // PC更新逻辑
  when(take_branch || take_jump) {
    pc_next := jump_target
    hazardUnit.io.flush_if := true.B
    hazardUnit.io.flush_id := true.B
  }

  // ===== MEM 阶段（访存） =====
  // 数据存储器访问
  val mem_addr = ex_mem.alu_result
  val mem_wdata = ex_mem.rs2_data

  io.dmem.adr := mem_addr
  io.dmem.dat_w := mem_wdata
  io.dmem.we := ex_mem.ctrl.mem_write && ex_mem.valid
  io.dmem.stb := (ex_mem.ctrl.mem_read || ex_mem.ctrl.mem_write) && ex_mem.valid
  io.dmem.cyc := (ex_mem.ctrl.mem_read || ex_mem.ctrl.mem_write) && ex_mem.valid

  // 字节选择和对齐
  io.dmem.sel := MuxLookup(ex_mem.ctrl.mem_type.asUInt, "b1111".U)(Seq(
    MemAccessType.LB.asUInt -> "b0001".U,
    MemAccessType.LBU.asUInt -> "b0001".U,
    MemAccessType.SB.asUInt -> "b0001".U,
    MemAccessType.LH.asUInt -> "b0011".U,
    MemAccessType.LHU.asUInt -> "b0011".U,
    MemAccessType.SH.asUInt -> "b0011".U,
    MemAccessType.LW.asUInt -> "b1111".U,
    MemAccessType.SW.asUInt -> "b1111".U
  ))

  val mem_rdata_raw = io.dmem.dat_r
  val mem_valid = io.dmem.ack

  // Load数据符号扩展和对齐
  val mem_rdata = MuxLookup(ex_mem.ctrl.mem_type.asUInt, mem_rdata_raw)(Seq(
    MemAccessType.LB.asUInt -> Cat(Fill(24, mem_rdata_raw(7)), mem_rdata_raw(7, 0)),
    MemAccessType.LBU.asUInt -> Cat(Fill(24, 0.U), mem_rdata_raw(7, 0)),
    MemAccessType.LH.asUInt -> Cat(Fill(16, mem_rdata_raw(15)), mem_rdata_raw(15, 0)),
    MemAccessType.LHU.asUInt -> Cat(Fill(16, 0.U), mem_rdata_raw(15, 0)),
    MemAccessType.LW.asUInt -> mem_rdata_raw
  ))

  // ===== WB 阶段（写回） =====
  // 写回数据选择
  val wb_data = MuxLookup(mem_wb.ctrl.wb_sel.asUInt, mem_wb.alu_result)(Seq(
    WbSel.ALU.asUInt -> mem_wb.alu_result,
    WbSel.MEM.asUInt -> mem_wb.mem_data,
    WbSel.PC4.asUInt -> (mem_wb.pc + 4.U)
  ))

  // 寄存器文件写入
  regFile.io.rd_addr := mem_wb.rd_addr
  regFile.io.rd_data := wb_data
  regFile.io.rd_wen := mem_wb.ctrl.reg_write && mem_wb.valid

  // ===== 流水线更新 =====
  // PC更新
  when(!hazardUnit.io.stall_if) {
    pc_reg := pc_next
  }

  // IF/ID更新
  when(hazardUnit.io.flush_if || hazardUnit.io.flush_id) {
    if_id.valid := false.B
    if_id.instr := 0.U
  }.elsewhen(!hazardUnit.io.stall_id) {
    if_id.pc := pc_reg
    if_id.instr := if_instr
    if_id.valid := if_valid
  }

  // ID/EX更新
  when(hazardUnit.io.flush_ex) {
    id_ex.valid := false.B
    id_ex.ctrl := 0.U.asTypeOf(new ControlSignals)
  }.otherwise {
    id_ex.pc := if_id.pc
    id_ex.rs1_data := regFile.io.rs1_data
    id_ex.rs2_data := regFile.io.rs2_data
    id_ex.imm := immGen.io.imm
    id_ex.rs1_addr := rs1_addr
    id_ex.rs2_addr := rs2_addr
    id_ex.rd_addr := rd_addr
    id_ex.ctrl := control.io.ctrl
    id_ex.valid := if_id.valid
  }

  // EX/MEM更新
  ex_mem.pc := id_ex.pc
  ex_mem.alu_result := alu.io.result
  ex_mem.rs2_data := forward_b_data
  ex_mem.rd_addr := id_ex.rd_addr
  ex_mem.ctrl := id_ex.ctrl
  ex_mem.valid := id_ex.valid && !(take_branch || take_jump)

  // MEM/WB更新
  mem_wb.pc := ex_mem.pc
  mem_wb.alu_result := ex_mem.alu_result
  mem_wb.mem_data := mem_rdata
  mem_wb.rd_addr := ex_mem.rd_addr
  mem_wb.ctrl := ex_mem.ctrl
  mem_wb.valid := ex_mem.valid && (!ex_mem.ctrl.mem_read || mem_valid)
}
