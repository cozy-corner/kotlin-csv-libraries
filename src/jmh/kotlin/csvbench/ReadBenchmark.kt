package csvbench

import org.openjdk.jmh.annotations.Benchmark
import org.openjdk.jmh.annotations.BenchmarkMode
import org.openjdk.jmh.annotations.Mode
import org.openjdk.jmh.annotations.OutputTimeUnit
import org.openjdk.jmh.annotations.Param
import org.openjdk.jmh.annotations.Scope
import org.openjdk.jmh.annotations.Setup
import org.openjdk.jmh.annotations.State
import org.openjdk.jmh.infra.Blackhole
import java.util.concurrent.TimeUnit

@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
class ReadBenchmark {
    @Param
    lateinit var dataset: Dataset

    @Param
    lateinit var library: Library

    private lateinit var bytes: ByteArray

    @Setup
    fun setup() {
        bytes = DataGenerator.generate(dataset, rowCount = 200_000).bytes
    }

    @Benchmark
    fun read(blackhole: Blackhole) {
        library.read(bytes, BlackholeSink(blackhole))
    }

    private class BlackholeSink(private val blackhole: Blackhole) : RowSink {
        override fun field(value: String) = blackhole.consume(value)
        override fun endRow() {}
    }
}
