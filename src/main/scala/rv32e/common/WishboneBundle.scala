package rv32e.common

import chisel3._
import chisel3.util._

// Wishbone B4 Pipeline 接口定义
class WishboneIO(val addrWidth: Int = 32, val dataWidth: Int = 32) extends Bundle {
  // Master → Slave 信号
  val adr = Output(UInt(addrWidth.W))      // 地址线
  val dat_w = Output(UInt(dataWidth.W))    // 写数据
  val we = Output(Bool())                  // 写使能 (1=写, 0=读)
  val sel = Output(UInt((dataWidth/8).W))  // 字节选择 (4 bits for 32-bit bus)
  val stb = Output(Bool())                 // Strobe 信号 (传输有效)
  val cyc = Output(Bool())                 // Cycle 信号 (总线周期有效)

  // Slave → Master 信号
  val dat_r = Input(UInt(dataWidth.W))     // 读数据
  val ack = Input(Bool())                  // 应答信号 (传输完成)
  val err = Input(Bool())                  // 错误信号
}

// Wishbone Master 接口（从Master视角）
class WishboneMaster(addrWidth: Int = 32, dataWidth: Int = 32) extends Bundle {
  val adr = Output(UInt(addrWidth.W))
  val dat_w = Output(UInt(dataWidth.W))
  val we = Output(Bool())
  val sel = Output(UInt((dataWidth/8).W))
  val stb = Output(Bool())
  val cyc = Output(Bool())
  val dat_r = Input(UInt(dataWidth.W))
  val ack = Input(Bool())
  val err = Input(Bool())
}

// Wishbone Slave 接口（从Slave视角）
class WishboneSlave(addrWidth: Int = 32, dataWidth: Int = 32) extends Bundle {
  val adr = Input(UInt(addrWidth.W))
  val dat_w = Input(UInt(dataWidth.W))
  val we = Input(Bool())
  val sel = Input(UInt((dataWidth/8).W))
  val stb = Input(Bool())
  val cyc = Input(Bool())
  val dat_r = Output(UInt(dataWidth.W))
  val ack = Output(Bool())
  val err = Output(Bool())
}

// Wishbone 连接辅助对象
object WishboneConnect {
  def apply(master: WishboneMaster, slave: WishboneSlave): Unit = {
    slave.adr := master.adr
    slave.dat_w := master.dat_w
    slave.we := master.we
    slave.sel := master.sel
    slave.stb := master.stb
    slave.cyc := master.cyc
    master.dat_r := slave.dat_r
    master.ack := slave.ack
    master.err := slave.err
  }
}
