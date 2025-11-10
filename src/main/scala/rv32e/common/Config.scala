package rv32e.common

import chisel3._

// SoC 配置参数
case class SoCConfig(
  // 处理器配置
  xlen: Int = 32,              // 数据宽度
  numRegs: Int = 16,           // RV32E: 16个寄存器

  // 存储器配置
  ramSize: Int = 256 * 1024,   // 256KB SRAM
  ramBase: Long = 0x80000000L,

  // Flash 配置
  flashSize: Int = 16 * 1024 * 1024,  // 16MB Flash
  flashBase: Long = 0x10000000L,

  // 时钟配置
  clkFreq: Int = 50000000,     // 50 MHz

  // UART 配置
  uartBase: Long = 0x20000000L,
  uartBaudRate: Int = 115200,

  // GPIO 配置
  gpioBase: Long = 0x20010000L,
  gpioWidth: Int = 32,

  // SPI Master 配置
  spiBase: Long = 0x20020000L,

  // I2C Master 配置
  i2cBase: Long = 0x20030000L
) {
  // 计算波特率分频值
  def getBaudDivisor: Int = clkFreq / uartBaudRate

  // 地址范围检查
  def isFlashAddr(addr: UInt): Bool = {
    (addr >= flashBase.U) && (addr < (flashBase + flashSize).U)
  }

  def isRamAddr(addr: UInt): Bool = {
    (addr >= ramBase.U) && (addr < (ramBase + ramSize).U)
  }

  def isUartAddr(addr: UInt): Bool = {
    (addr >= uartBase.U) && (addr < (uartBase + 0x10000).U)
  }

  def isGpioAddr(addr: UInt): Bool = {
    (addr >= gpioBase.U) && (addr < (gpioBase + 0x10000).U)
  }

  def isSpiAddr(addr: UInt): Bool = {
    (addr >= spiBase.U) && (addr < (spiBase + 0x10000).U)
  }

  def isI2cAddr(addr: UInt): Bool = {
    (addr >= i2cBase.U) && (addr < (i2cBase + 0x10000).U)
  }
}

// 默认配置
object DefaultConfig {
  def apply(): SoCConfig = SoCConfig()
}

// RISC-V 指令类型
object InstrType extends ChiselEnum {
  val R, I, S, B, U, J, INVALID = Value
}

// ALU 操作码
object AluOp extends ChiselEnum {
  val ADD, SUB, AND, OR, XOR, SLT, SLTU, SLL, SRL, SRA, COPY_A, COPY_B = Value
}

// 分支类型
object BranchType extends ChiselEnum {
  val NONE, BEQ, BNE, BLT, BGE, BLTU, BGEU = Value
}

// 内存访问类型
object MemAccessType extends ChiselEnum {
  val NONE, LB, LH, LW, LBU, LHU, SB, SH, SW = Value
}

// 写回数据源
object WbSel extends ChiselEnum {
  val ALU, MEM, PC4 = Value
}

// RISC-V 指令操作码
object Opcode {
  val LOAD      = "b0000011".U(7.W)
  val STORE     = "b0100011".U(7.W)
  val BRANCH    = "b1100011".U(7.W)
  val JALR      = "b1100111".U(7.W)
  val JAL       = "b1101111".U(7.W)
  val OP_IMM    = "b0010011".U(7.W)
  val OP        = "b0110011".U(7.W)
  val AUIPC     = "b0010111".U(7.W)
  val LUI       = "b0110111".U(7.W)
  val SYSTEM    = "b1110011".U(7.W)
}

// Funct3 定义
object Funct3 {
  // Branch
  val BEQ  = "b000".U(3.W)
  val BNE  = "b001".U(3.W)
  val BLT  = "b100".U(3.W)
  val BGE  = "b101".U(3.W)
  val BLTU = "b110".U(3.W)
  val BGEU = "b111".U(3.W)

  // Load
  val LB  = "b000".U(3.W)
  val LH  = "b001".U(3.W)
  val LW  = "b010".U(3.W)
  val LBU = "b100".U(3.W)
  val LHU = "b101".U(3.W)

  // Store
  val SB = "b000".U(3.W)
  val SH = "b001".U(3.W)
  val SW = "b010".U(3.W)

  // ALU
  val ADD_SUB = "b000".U(3.W)
  val SLL     = "b001".U(3.W)
  val SLT     = "b010".U(3.W)
  val SLTU    = "b011".U(3.W)
  val XOR     = "b100".U(3.W)
  val SRL_SRA = "b101".U(3.W)
  val OR      = "b110".U(3.W)
  val AND     = "b111".U(3.W)
}

// 外设寄存器偏移地址
object UartRegs {
  val TXDATA = 0x00
  val RXDATA = 0x04
  val STATUS = 0x08
  val BAUD   = 0x0C
  val CTRL   = 0x10
}

object GpioRegs {
  val DATA_IN  = 0x00
  val DATA_OUT = 0x04
  val DIR      = 0x08
  val OE       = 0x0C
}

object SpiRegs {
  val CTRL = 0x00
  val DIV  = 0x04
  val DATA = 0x08
  val CS   = 0x0C
}

object I2cRegs {
  val CTRL   = 0x00
  val STATUS = 0x04
  val DATA   = 0x08
  val ADDR   = 0x0C
  val DIV    = 0x10
}
