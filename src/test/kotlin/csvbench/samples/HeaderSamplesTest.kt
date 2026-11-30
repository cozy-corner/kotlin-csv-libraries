package csvbench.samples

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.io.InputStream
import kotlin.test.assertEquals

@Suppress("RemoveRedundantBackticks")
class HeaderSamplesTest {
    @ParameterizedTest(name = "{0}")
    @MethodSource("samples")
    fun `ヘッダー付きCSVをデータクラスのリストに変換できる`(name: String, sample: (InputStream) -> List<Person>) {
        // given
        val csv = "name,age\nAlice,30\nBob,25\n"

        // when
        val people = sample(csv.byteInputStream())

        // then
        assertEquals(listOf(Person("Alice", 30), Person("Bob", 25)), people)
    }

    companion object {
        @JvmStatic
        fun samples(): List<Arguments> = listOf(
            Arguments.of("kotlin-csv 2", ::kotlinCsv2),
            Arguments.of("kotlin-csv 1", ::kotlinCsv1),
            Arguments.of("Commons CSV", ::commonsCsv),
            Arguments.of("FastCSV", ::fastCsv),
            Arguments.of("univocity", ::univocity),
            Arguments.of("Jackson", ::jackson),
            Arguments.of("OpenCSV", ::openCsv),
        )
    }
}
