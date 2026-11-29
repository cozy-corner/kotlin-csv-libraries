package csvbench

import kotlin.random.Random

enum class Dataset { NO_SPECIAL_CHARS, WITH_COMMA_NEWLINE_QUOTE_JAPANESE }

class GeneratedCsv(val rows: List<List<String>>, val bytes: ByteArray)

object DataGenerator {
    const val COLUMNS = 10

    private val words = listOf(
        "alpha", "bravo", "charlie", "delta", "echo", "foxtrot", "golf", "hotel",
        "india", "juliet", "kilo", "lima", "mike", "november", "oscar", "papa",
    )
    private val japanese = listOf("東京", "大阪", "名古屋", "札幌", "福岡", "株式会社", "テスト", "データ")

    fun generate(dataset: Dataset, rowCount: Int, seed: Long = 42): GeneratedCsv {
        val random = Random(seed)
        val rows = ArrayList<List<String>>(rowCount + 1)
        rows += List(COLUMNS) { "col$it" }
        repeat(rowCount) { i -> rows += List(COLUMNS) { c -> field(dataset, random, i, c) } }
        return GeneratedCsv(rows, encode(rows).toByteArray(Charsets.UTF_8))
    }

    private fun field(dataset: Dataset, random: Random, row: Int, column: Int): String = when (column) {
        0 -> row.toString()
        1 -> random.nextInt(0, 1_000_000).toString()
        2 -> "%.2f".format(random.nextDouble(0.0, 100_000.0))
        3 -> "2026-%02d-%02d".format(random.nextInt(1, 13), random.nextInt(1, 29))
        else -> text(dataset, random)
    }

    private fun text(dataset: Dataset, random: Random): String {
        val parts = List(random.nextInt(1, 6)) { words[random.nextInt(words.size)] }
        if (dataset == Dataset.NO_SPECIAL_CHARS) return parts.joinToString(" ")
        return when (random.nextInt(5)) {
            0 -> parts.joinToString(", ")
            1 -> "\"${parts.first()}\" ${parts.drop(1).joinToString(" ")}"
            2 -> parts.joinToString("\n")
            3 -> parts.joinToString(" ") + " " + japanese[random.nextInt(japanese.size)]
            else -> parts.joinToString(" ")
        }
    }

    private fun encode(rows: List<List<String>>): String = buildString {
        for (row in rows) {
            row.forEachIndexed { i, value ->
                if (i > 0) append(',')
                if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                    append('"').append(value.replace("\"", "\"\"")).append('"')
                } else {
                    append(value)
                }
            }
            append('\n')
        }
    }
}
