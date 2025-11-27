# CLAUDE.md - AI Assistant Guide for RV32E SoC Project

This document provides comprehensive guidance for AI assistants (like Claude) working on this codebase.

## Project Overview

**RV32E SoC** is a complete System-on-Chip implementation featuring a RISC-V RV32E 5-stage pipelined processor written in Chisel 6.5.

### Key Characteristics
- **Language**: Chisel 6.5 (Scala 2.13.12)
- **Architecture**: RISC-V RV32E (16 registers, embedded profile)
- **Pipeline**: 5-stage (IF → ID → EX → MEM → WB)
- **Bus**: Wishbone B4 Pipeline
- **Build Tool**: Mill 0.11+
- **Target**: FPGA synthesis (fully synthesizable)

### Project Status
✅ **Complete and verified** - All modules implemented, tested, and synthesis-compliant

## Repository Structure

```
rv32e-2/
├── build.sc                          # Mill build configuration
├── src/
│   ├── main/scala/rv32e/
│   │   ├── common/                   # Common definitions (2 files)
│   │   │   ├── Config.scala          # SoC config, enums, constants
│   │   │   └── WishboneBundle.scala  # Wishbone interface definitions
│   │   ├── core/                     # Processor core (8 files)
│   │   │   ├── ALU.scala             # Arithmetic Logic Unit
│   │   │   ├── BranchComp.scala      # Branch comparator
│   │   │   ├── Control.scala         # Instruction decoder & control
│   │   │   ├── HazardUnit.scala      # Hazard detection & forwarding
│   │   │   ├── ImmGen.scala          # Immediate generator
│   │   │   ├── PipelineRegs.scala    # Pipeline register bundles
│   │   │   ├── RegFile.scala         # Register file (16 regs)
│   │   │   └── RV32ECore.scala       # Complete processor core
│   │   ├── peripheral/               # Peripherals (5 files)
│   │   │   ├── GPIO.scala            # 32-bit GPIO controller
│   │   │   ├── I2CMaster.scala       # I2C master controller
│   │   │   ├── SPIFlash.scala        # SPI Flash controller
│   │   │   ├── SPIMaster.scala       # SPI master controller
│   │   │   └── UART.scala            # UART controller
│   │   └── soc/                      # SoC integration (3 files)
│   │       ├── RV32ESoC.scala        # Top-level SoC module
│   │       ├── SRAM.scala            # 256KB SRAM controller
│   │       └── WishboneCrossbar.scala # Bus interconnect
│   └── test/scala/rv32e/             # Test suites (8 files)
│       ├── core/                     # Core tests (ALU, RegFile)
│       ├── peripheral/               # Peripheral tests (5 files)
│       └── soc/                      # SoC integration test
├── software/
│   ├── app/                          # Application examples
│   ├── rtos/                         # RT-Thread port (simplified)
│   └── common/                       # Startup code, linker scripts
└── scripts/
    ├── build_all.sh                  # Complete build script
    └── run_tests.sh                  # Test runner script
```

## Memory Map

| Device       | Base Address  | Size    | Description            |
|--------------|---------------|---------|------------------------|
| SPI Flash    | 0x1000_0000   | 256 MB  | Boot ROM / Flash       |
| UART         | 0x2000_0000   | 64 KB   | UART controller        |
| GPIO         | 0x2001_0000   | 64 KB   | GPIO controller        |
| SPI Master   | 0x2002_0000   | 64 KB   | SPI master             |
| I2C Master   | 0x2003_0000   | 64 KB   | I2C master             |
| SRAM         | 0x8000_0000   | 256 KB  | Main memory            |

## Development Workflows

### Building Hardware (Chisel → Verilog)

```bash
# Compile Chisel code
mill rv32e.compile

# Generate Verilog
mill rv32e.runMain circt.stage.ChiselMain \
  --target-dir generated \
  --module rv32e.soc.RV32ESoC

# Complete build (uses script)
./scripts/build_all.sh
```

### Running Tests

```bash
# Run all tests
mill rv32e.test

# Run specific test
mill rv32e.test.testOnly rv32e.core.ALUTest

# Use test script
./scripts/run_tests.sh
```

### Software Development

**Requirements**: RISC-V GNU Toolchain with RV32E support
- Compiler: `riscv64-unknown-elf-gcc`
- Target: `-march=rv32e -mabi=ilp32e`

```bash
# Build applications
cd software/app && make

# Build RT-Thread
cd software/rtos && make
```

## Code Conventions

### Chisel 6.5 Best Practices

#### 1. Module Definition
```scala
class MyModule extends Module {
  val io = IO(new Bundle {
    val input = Input(UInt(32.W))
    val output = Output(UInt(32.W))
  })
  // Module logic
}
```

#### 2. Register Initialization
**ALWAYS** use `RegInit`, never bare `Reg`:
```scala
// ✅ CORRECT
val counter = RegInit(0.U(32.W))
val state = RegInit(Idle)

// ❌ WRONG - deprecated in Chisel 6.5
val counter = Reg(UInt(32.W))
```

#### 3. Memory Declaration
Use `SyncReadMem` for synthesizable memory:
```scala
// ✅ CORRECT
val mem = SyncReadMem(1024, UInt(32.W))
val data = mem.read(addr, enable)
mem.write(addr, data)

// ❌ WRONG - deprecated
val mem = Mem(1024, UInt(32.W))
```

#### 4. ChiselEnum Usage
```scala
// Define enums in common/Config.scala
object MyEnum extends ChiselEnum {
  val State1, State2, State3 = Value
}

// Use in modules
val state = RegInit(MyEnum.State1)
switch(state) {
  is(MyEnum.State1) { /* ... */ }
  is(MyEnum.State2) { /* ... */ }
}
```

#### 5. Wishbone Interface Connections
```scala
// Use Flipped for slave interfaces
val io = IO(new Bundle {
  val wb = Flipped(new WishboneSlave(32, 32))
})

// Connect using helper
WishboneConnect(masterPort, slavePort)
```

### Synthesis Constraints

**CRITICAL**: This codebase is **fully synthesizable**. When modifying:

#### 1. SRAM Read-Modify-Write Pattern
**NEVER** use read-modify-write in the same cycle:
```scala
// ❌ NOT SYNTHESIZABLE
when(write_enable) {
  val oldData = mem.read(addr)  // BAD: read in when block
  val newData = oldData | mask
  mem.write(addr, newData)
}

// ✅ SYNTHESIZABLE - Use byte banks
val mem0 = SyncReadMem(size, UInt(8.W))
val mem1 = SyncReadMem(size, UInt(8.W))
// Write with independent enables per bank
when(sel(0)) { mem0.write(addr, data(7,0)) }
when(sel(1)) { mem1.write(addr, data(15,8)) }
```

#### 2. Combinational Logic
Always provide default values:
```scala
// Default output
io.result := 0.U

switch(opcode) {
  is(Op1) { io.result := a + b }
  is(Op2) { io.result := a - b }
  // All cases covered
}
```

#### 3. Clock Domain
- **Single clock domain** - all logic uses implicit clock
- **Synchronous reset** - all RegInit registers
- **No clock crossing** - avoid CDC issues

### Naming Conventions

| Type          | Convention        | Example                |
|---------------|-------------------|------------------------|
| Modules       | PascalCase        | `ALU`, `RV32ECore`     |
| Signals       | camelCase         | `writeData`, `memAddr` |
| Bundles       | PascalCase        | `WishboneMaster`       |
| Enums         | PascalCase object | `AluOp`, `InstrType`   |
| Constants     | UPPER_SNAKE       | `UART_BASE`            |
| Files         | PascalCase.scala  | `ALU.scala`            |

### Package Structure

All Scala code lives under package `rv32e`:
```scala
package rv32e.core      // Processor core
package rv32e.peripheral // Peripherals
package rv32e.soc       // SoC integration
package rv32e.common    // Shared definitions
```

## Common Tasks for AI Assistants

### Adding a New Peripheral

1. **Create module** in `src/main/scala/rv32e/peripheral/NewPeripheral.scala`
2. **Implement Wishbone slave interface**:
   ```scala
   class NewPeripheral extends Module {
     val io = IO(new Bundle {
       val wb = Flipped(new WishboneSlave(32, 32))
       // External pins
     })
   ```
3. **Add register map** to `common/Config.scala`
4. **Create test** in `src/test/scala/rv32e/peripheral/NewPeripheralTest.scala`
5. **Integrate in SoC** (`soc/RV32ESoC.scala` and `soc/WishboneCrossbar.scala`)
6. **Update memory map** in this file and README.md

### Modifying the Pipeline

**CAUTION**: Pipeline changes affect hazard detection. Update:
1. `core/RV32ECore.scala` - main pipeline logic
2. `core/HazardUnit.scala` - forwarding and stalls
3. `core/PipelineRegs.scala` - pipeline register bundles
4. Add/update tests

### Adding Instructions

1. **Add opcode/funct3** to `common/Config.scala`
2. **Update decoder** in `core/Control.scala`
3. **Update ALU** if needed in `core/ALU.scala`
4. **Update ImmGen** if new format in `core/ImmGen.scala`
5. **Add tests** covering new instruction

### Writing Tests

Use ChiselTest framework (version 6.0.0):
```scala
package rv32e.core

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class MyModuleTest extends AnyFlatSpec with ChiselScalatestTester {
  "MyModule" should "do something" in {
    test(new MyModule) { dut =>
      dut.io.input.poke(42.U)
      dut.clock.step()
      dut.io.output.expect(84.U)
    }
  }
}
```

## Important Files to Review

### Before Modifying Core
- `core/RV32ECore.scala` - Complete pipeline implementation
- `core/HazardUnit.scala` - Data forwarding logic
- `common/Config.scala` - All enums and constants

### Before Adding Peripherals
- `peripheral/UART.scala` - Example peripheral with state machine
- `soc/WishboneCrossbar.scala` - Bus arbitration
- `common/WishboneBundle.scala` - Interface specification

### Before Synthesis
- `SYNTHESIS_COMPLIANCE_REPORT.md` - Synthesis requirements
- `soc/SRAM.scala` - Example of synthesis-safe memory

## Configuration System

SoC configuration is centralized in `common/Config.scala`:

```scala
case class SoCConfig(
  xlen: Int = 32,
  numRegs: Int = 16,        // RV32E specific
  ramSize: Int = 256 * 1024,
  ramBase: Long = 0x80000000L,
  // ... more config
)

// Usage
val config = DefaultConfig()
val pc = RegInit(config.flashBase.U(32.W))
```

## Testing Strategy

### Unit Tests (8 files)
- Each module has dedicated test
- Tests use ChiselTest peek/poke
- Located in `src/test/scala/rv32e/`

### Test Coverage
- ✅ ALU operations (all 12 ops)
- ✅ Register file (read/write, x0 hardwired)
- ✅ All peripherals (UART, GPIO, SPI, I2C)
- ✅ SPI Flash read operations
- ✅ SoC integration (basic instantiation)

### Running Tests
```bash
# All tests
./scripts/run_tests.sh

# Single test
mill rv32e.test.testOnly rv32e.peripheral.UARTTest
```

## Critical Design Decisions

### 1. RV32E vs RV32I
- **16 registers** (x0-x15) instead of 32
- Smaller register file for embedded systems
- Software must use `-march=rv32e -mabi=ilp32e`

### 2. Pipeline Hazards
- **Data forwarding**: EX/MEM → EX, MEM/WB → EX
- **Load-Use stall**: 1 cycle penalty
- **Branch penalty**: 2 cycles (predicted not-taken)

### 3. SRAM Implementation
Uses 4 independent byte banks for true byte-enable:
- Fully synthesizable
- Maps to FPGA block RAM
- No read-modify-write issues

### 4. No Interrupts (Yet)
- Current design: no interrupt support
- Polled I/O only
- **Future work**: Add interrupt controller

### 5. Boot Flow
1. Reset → PC = 0x1000_0000 (Flash)
2. Boot loader copies program to RAM
3. Jump to 0x8000_0000 (RAM)
4. Application runs from RAM

## Build System (Mill)

Mill configuration in `build.sc`:
- **Scala version**: 2.13.12
- **Chisel version**: 6.5.0
- **Test framework**: ScalaTest 3.2.18, ChiselTest 6.0.0

Common commands:
```bash
mill rv32e.compile           # Compile only
mill rv32e.test             # Run tests
mill rv32e.runMain <Main>   # Run main class
mill clean                  # Clean build
```

## Documentation Files

- `README.md` - User-facing documentation (Chinese)
- `IMPLEMENTATION_SUMMARY.md` - Implementation details
- `SYNTHESIS_COMPLIANCE_REPORT.md` - Synthesis verification
- `VERIFICATION_SUMMARY.txt` - Verification checklist
- `CLAUDE.md` - This file (AI assistant guide)

## Common Pitfalls to Avoid

### 1. Using Deprecated Chisel APIs
❌ `Reg()`, `Mem()`, `Vec.fill()` without `VecInit`
✅ Use `RegInit()`, `SyncReadMem()`, `VecInit(Seq.fill())`

### 2. Forgetting Reset Values
All registers **must** have initialization:
```scala
val state = RegInit(Idle)  // ✅
val counter = RegInit(0.U)  // ✅
```

### 3. Read-Modify-Write in Memory
See SRAM implementation for correct pattern

### 4. Missing Default Values
Combinational logic needs defaults to avoid latches

### 5. Incorrect RV32E Register Usage
Register x16-x31 **do not exist** in RV32E!

## Performance Characteristics

| Metric              | Value        |
|---------------------|--------------|
| Target Frequency    | 50 MHz       |
| Ideal CPI           | 1.0          |
| Actual CPI          | 1.3-1.5      |
| Load-Use Penalty    | 1 cycle      |
| Branch Penalty      | 2 cycles     |
| SRAM Latency        | 1 cycle      |

## Git Workflow

Current branch: `claude/claude-md-migzt416a0837tof-011jMuvnxdYfo5V2vcZ4PmK6`

Commit conventions:
- Clear, descriptive messages
- Reference modified modules
- Group related changes

Recent commits show pattern:
```
Add verification summary document
Fix SRAM synthesizability and add compliance report
Complete RV32E SoC implementation
```

## When to Ask for Clarification

1. **Architecture changes** - Pipeline modifications, ISA extensions
2. **Memory map changes** - Address conflicts, new peripherals
3. **Synthesis targets** - If targeting non-FPGA platforms
4. **Software toolchain** - If RISC-V toolchain missing
5. **Verification requirements** - Formal verification needs

## Quick Reference

### File Organization by Task

**Core ISA changes**: `core/*.scala`
**Add peripheral**: `peripheral/*.scala` + `soc/WishboneCrossbar.scala`
**Memory changes**: `soc/SRAM.scala`
**Config/constants**: `common/Config.scala`
**Bus changes**: `common/WishboneBundle.scala`, `soc/WishboneCrossbar.scala`
**Testing**: `test/**/*Test.scala`

### Key Constants

```scala
XLEN = 32
NUM_REGS = 16  // RV32E
RAM_SIZE = 256 * 1024
FLASH_BASE = 0x1000_0000
RAM_BASE = 0x8000_0000
UART_BASE = 0x2000_0000
```

### Typical Edit Workflow

1. Read relevant module and tests
2. Understand dependencies (Config, interfaces)
3. Make changes (preserve synthesis compliance)
4. Update/add tests
5. Run tests: `mill rv32e.test.testOnly <TestName>`
6. Verify compilation: `mill rv32e.compile`
7. Update documentation if needed

---

**Version**: 1.0
**Last Updated**: 2025-11-27
**Project Status**: ✅ Complete and verified
**Chisel Version**: 6.5.0
**Synthesizable**: ✅ Yes (FPGA-ready)
