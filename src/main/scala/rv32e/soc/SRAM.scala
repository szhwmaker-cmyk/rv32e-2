package rv32e.soc

import chisel3._
import chisel3.util._
import rv32e.common._

// SRAM 控制器 - 可综合版本
class SRAM(size: Int = 256 * 1024) extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
  })

  // 内存数组 - 使用4个字节bank实现字节写使能
  val wordSize = size / 4
  val mem0 = SyncReadMem(wordSize, UInt(8.W))  // 字节0
  val mem1 = SyncReadMem(wordSize, UInt(8.W))  // 字节1
  val mem2 = SyncReadMem(wordSize, UInt(8.W))  // 字节2
  val mem3 = SyncReadMem(wordSize, UInt(8.W))  // 字节3

  // Wishbone接口信号
  val addr = io.wb.adr(log2Ceil(wordSize) + 1, 2)  // 字地址
  val writeData = io.wb.dat_w

  // 延迟一个周期的应答
  val ack_reg = RegNext(io.wb.cyc && io.wb.stb, false.B)
  io.wb.ack := ack_reg
  io.wb.err := false.B

  // 读操作 - 每个bank独立读取
  val read_enable = io.wb.cyc && io.wb.stb && !io.wb.we
  val read_data0 = mem0.read(addr, read_enable)
  val read_data1 = mem1.read(addr, read_enable)
  val read_data2 = mem2.read(addr, read_enable)
  val read_data3 = mem3.read(addr, read_enable)

  val read_data = Cat(read_data3, read_data2, read_data1, read_data0)
  io.wb.dat_r := RegNext(read_data, 0.U)

  // 写操作 - 每个bank根据sel独立写入
  when(io.wb.cyc && io.wb.stb && io.wb.we) {
    when(io.wb.sel(0)) {
      mem0.write(addr, writeData(7, 0))
    }
    when(io.wb.sel(1)) {
      mem1.write(addr, writeData(15, 8))
    }
    when(io.wb.sel(2)) {
      mem2.write(addr, writeData(23, 16))
    }
    when(io.wb.sel(3)) {
      mem3.write(addr, writeData(31, 24))
    }
  }
}

// 带初始化的SRAM（用于加载程序）
class SRAMWithInit(size: Int = 256 * 1024, initFile: String = "") extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
  })

  val wordSize = size / 4

  // 使用4个字节bank
  val mem0 = SyncReadMem(wordSize, UInt(8.W))
  val mem1 = SyncReadMem(wordSize, UInt(8.W))
  val mem2 = SyncReadMem(wordSize, UInt(8.W))
  val mem3 = SyncReadMem(wordSize, UInt(8.W))

  val addr = io.wb.adr(log2Ceil(wordSize) + 1, 2)
  val writeData = io.wb.dat_w

  val ack_reg = RegNext(io.wb.cyc && io.wb.stb, false.B)
  io.wb.ack := ack_reg
  io.wb.err := false.B

  // 读操作
  val read_enable = io.wb.cyc && io.wb.stb && !io.wb.we
  val read_data0 = mem0.read(addr, read_enable)
  val read_data1 = mem1.read(addr, read_enable)
  val read_data2 = mem2.read(addr, read_enable)
  val read_data3 = mem3.read(addr, read_enable)

  val read_data = Cat(read_data3, read_data2, read_data1, read_data0)
  io.wb.dat_r := RegNext(read_data, 0.U)

  // 写操作
  when(io.wb.cyc && io.wb.stb && io.wb.we) {
    when(io.wb.sel(0)) {
      mem0.write(addr, writeData(7, 0))
    }
    when(io.wb.sel(1)) {
      mem1.write(addr, writeData(15, 8))
    }
    when(io.wb.sel(2)) {
      mem2.write(addr, writeData(23, 16))
    }
    when(io.wb.sel(3)) {
      mem3.write(addr, writeData(31, 24))
    }
  }
}
