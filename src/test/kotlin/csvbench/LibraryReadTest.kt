package csvbench

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import kotlin.test.assertEquals

@Suppress("RemoveRedundantBackticks")
class LibraryReadTest {
    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `特殊文字のないフィールドはそのまま読める`(library: Library) {
        // given
        val csv = "id,name\n1,alpha bravo\n"

        // when
        val rows = library.readAll(csv)

        // then
        assertEquals(listOf(listOf("id", "name"), listOf("1", "alpha bravo")), rows)
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `クォート内のカンマは区切りとして扱わない`(library: Library) {
        // given
        val csv = "1,\"alpha, bravo\"\n"

        // when
        val rows = library.readAll(csv)

        // then
        assertEquals(listOf(listOf("1", "alpha, bravo")), rows)
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `クォート内の改行は行の終わりとして扱わない`(library: Library) {
        // given
        val csv = "1,\"alpha\nbravo\"\n2,charlie\n"

        // when
        val rows = library.readAll(csv)

        // then
        assertEquals(listOf(listOf("1", "alpha\nbravo"), listOf("2", "charlie")), rows)
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `二重にしたダブルクォートはフィールドの先頭・途中・末尾のどこでも1文字に戻す`(library: Library) {
        // given
        val csv = "\"\"\"alpha\"\" bravo\",\"say \"\"hi\"\" now\",\"end\"\"\"\n"

        // when
        val rows = library.readAll(csv)

        // then
        assertEquals(listOf(listOf("\"alpha\" bravo", "say \"hi\" now", "end\"")), rows)
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `UTF-8の日本語を文字化けせずに読める`(library: Library) {
        // given
        val csv = "1,東京 株式会社\n"

        // when
        val rows = library.readAll(csv)

        // then
        assertEquals(listOf(listOf("1", "東京 株式会社")), rows)
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `内部バッファより長いクォート付きフィールドも途切れずに読める`(library: Library) {
        // given
        val longValue = "alpha, \"bravo\"\n".repeat(20_000)
        val csv = "1,\"${longValue.replace("\"", "\"\"")}\"\n2,charlie\n"

        // when
        val rows = library.readAll(csv)

        // then
        assertEquals(listOf(listOf("1", longValue), listOf("2", "charlie")), rows)
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `ヘッダー付きではヘッダー行を値として返さず、列名で指定した順に値を取り出す`(library: Library) {
        // given
        val csv = "id,name\n1,alpha\n2,bravo\n"

        // when
        val rows = library.readAllWithHeader(csv, columns = listOf("name", "id"))

        // then
        assertEquals(listOf(listOf("alpha", "1"), listOf("bravo", "2")), rows)
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Library::class)
    fun `ヘッダー付きでもクォート付きフィールドと空フィールドを読み分ける`(library: Library) {
        // given
        val csv = "id,name,note\n1,\"alpha, \"\"bravo\"\"\ncharlie\",\n"

        // when
        val rows = library.readAllWithHeader(csv, columns = listOf("id", "name", "note"))

        // then
        assertEquals(listOf(listOf("1", "alpha, \"bravo\"\ncharlie", "")), rows)
    }

    private fun Library.readAll(csv: String): List<List<String>> {
        val sink = CollectingSink()
        read(csv.toByteArray(Charsets.UTF_8), sink)
        return sink.rows
    }

    private fun Library.readAllWithHeader(csv: String, columns: List<String>): List<List<String>> {
        val sink = CollectingSink()
        readWithHeader(csv.toByteArray(Charsets.UTF_8), columns, sink)
        return sink.rows
    }

    private class CollectingSink : RowSink {
        val rows = ArrayList<List<String>>()
        private var current = ArrayList<String>()

        override fun field(value: String) {
            current += value
        }

        override fun endRow() {
            rows += current
            current = ArrayList()
        }
    }
}
