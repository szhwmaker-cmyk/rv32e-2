package rv32e.soc

import chisel3._
import chisel3.util._
import rv32e.common._

// SRAM 控制器
class SRAM(size: Int = 256 * 1024) extends Module {  // 默认256KB
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
  })

  // 内存数组 (按字节组织，但以字为单位访问)
  val wordSize = size / 4
  val mem = SyncReadMem(wordSize, UInt(32.W))

  // Wishbone接口信号
  val addr = io.wb.adr(log2Ceil(wordSize) + 1, 2)  // 字地址
  val writeData = io.wb.dat_w
  val readData = Wire(UInt(32.W))

  // 默认输出
  io.wb.dat_r := 0.U
  io.wb.ack := RegNext(io.wb.cyc && io.wb.stb)  // 延迟一个周期应答
  io.wb.err := false.B

  // 读操作
  readData := mem.read(addr, io.wb.cyc && io.wb.stb && !io.wb.we)
  io.wb.dat_r := RegNext(readData)

  // 写操作
  when(io.wb.cyc && io.wb.stb && io.wb.we) {
    // 字节写使能
    val writeMask = io.wb.sel
    val oldData = mem.read(addr)
    val newData = Wire(UInt(32.W))

    newData := Cat(
      Mux(writeMask(3), writeData(31, 24), oldData(31, 24)),
      Mux(writeMask(2), writeData(23, 16), oldData(23, 16)),
      Mux(writeMask(1), writeData(15, 8), oldData(15, 8)),
      Mux(writeMask(0), writeData(7, 0), oldData(7, 0))
    )

    mem.write(addr, newData)
  }
}

// 带初始化的SRAM（用于加载程序）
class SRAMWithInit(size: Int = 256 * 1024, initFile: String = "") extends Module {
  val io = IO(new Bundle {
    val wb = Flipped(new WishboneSlave(32, 32))
  })

  val wordSize = size / 4
  val mem = if (initFile.nonEmpty) {
    SyncReadMem(wordSize, UInt(32.W))  // TODO: 添加初始化支持
  } else {
    SyncReadMem(wordSize, UInt(32.W))
  }

  val addr = io.wb.adr(log2Ceil(wordSize) + 1, 2)
  val writeData = io.wb.dat_w
  val readData = Wire(UInt(32.W))

  io.wb.dat_r := 0.U
  io.wb.ack := RegNext(io.wb.cyc && io.wb.stb)
  io.wb.err := false.B

  readData := mem.read(addr, io.wb.cyc && io.wb.stb && !io.wb.we)
  io.wb.dat_r := RegNext(readData)

  when(io.wb.cyc && io.wb.stb && io.wb.we) {
    val writeMask = io.wb.sel
    val oldData = mem.read(addr)
    val newData = Wire(UInt(32.W))

    newData := Cat(
      Mux(writeMask(3), writeData(31, 24), oldData(31, 24)),
      Mux(writeMask(2), writeData(23, 16), oldData(23, 16)),
      Mux(writeMask(1), writeData(15, 8), oldData(15, 8)),
      Mux(writeMask(0), writeData(7, 0), oldData(7, 0))
    )

    mem.write(addr, newData)
  }
}
