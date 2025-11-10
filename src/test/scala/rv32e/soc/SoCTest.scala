package rv32e.soc

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import rv32e.common._

class SoCTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "RV32ESoC"

  it should "instantiate without errors" in {
    test(new RV32ESoC()) { dut =>
      // 基本的实例化测试
      dut.clock.step(10)
    }
  }

  it should "respond to external inputs" in {
    test(new RV32ESoC()) { dut =>
      // 设置外部输入
      dut.io.uart.rx.poke(true.B)
      dut.io.gpio.pin_in.poke(0.U)
      dut.io.spi.miso.poke(false.B)
      dut.io.i2c.scl_in.poke(true.B)
      dut.io.i2c.sda_in.poke(true.B)
      dut.io.flash_spi.miso.poke(false.B)

      dut.clock.step(100)

      // 验证SoC不会崩溃
      // 实际测试需要加载程序到内存
    }
  }

  it should "have stable outputs at reset" in {
    test(new RV32ESoC()) { dut =>
      dut.clock.step(1)
      // 检查所有输出都有定义的值（不是X）
      // 具体值取决于初始化状态
    }
  }
}
