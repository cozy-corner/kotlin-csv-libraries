package csvbench

import com.fasterxml.jackson.dataformat.csv.CsvMapper
import com.fasterxml.jackson.dataformat.csv.CsvParser
import com.fasterxml.jackson.dataformat.csv.CsvSchema
import com.jsoizo.kotlincsv.reader.read
import com.jsoizo.kotlincsv.reader.withHeader
import com.opencsv.CSVReaderBuilder
import com.opencsv.CSVReaderHeaderAwareBuilder
import com.opencsv.RFC4180ParserBuilder
import com.univocity.parsers.csv.CsvParserSettings
import org.apache.commons.csv.CSVFormat
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import com.github.doyaaaaaken.kotlincsv.dsl.csvReader as csvReaderV1
import com.jsoizo.kotlincsv.csvReader as csvReaderV2
import com.univocity.parsers.csv.CsvParser as UnivocityParser
import de.siegmar.fastcsv.reader.CsvReader as FastCsvReader

interface RowSink {
    fun field(value: String)
    fun endRow()
}

enum class Library(
    val read: (ByteArray, RowSink) -> Unit,
    val readWithHeader: (ByteArray, List<String>, RowSink) -> Unit,
) {
    KOTLIN_CSV_2(::readKotlinCsv2, ::readKotlinCsv2WithHeader),
    KOTLIN_CSV_1(::readKotlinCsv1, ::readKotlinCsv1WithHeader),
    COMMONS_CSV(::readCommonsCsv, ::readCommonsCsvWithHeader),
    FASTCSV(::readFastCsv, ::readFastCsvWithHeader),
    UNIVOCITY(::readUnivocity, ::readUnivocityWithHeader),
    JACKSON(::readJackson, ::readJacksonWithHeader),
    OPENCSV(::readOpenCsv, ::readOpenCsvWithHeader),
}

private val kotlinCsv2 = csvReaderV2()
private val kotlinCsv1 = csvReaderV1()
private val jacksonReader = CsvMapper().readerForListOf(String::class.java).with(CsvParser.Feature.WRAP_AS_ARRAY)
private val jacksonHeaderReader = CsvMapper().readerForMapOf(String::class.java).with(CsvSchema.emptySchema().withHeader())

private fun reader(bytes: ByteArray) = InputStreamReader(ByteArrayInputStream(bytes), Charsets.UTF_8)

fun readKotlinCsv2(bytes: ByteArray, sink: RowSink) {
    kotlinCsv2.read(ByteArrayInputStream(bytes)) { rows ->
        for (row in rows) {
            for (value in row) sink.field(value)
            sink.endRow()
        }
    }
}

fun readKotlinCsv1(bytes: ByteArray, sink: RowSink) {
    kotlinCsv1.open(ByteArrayInputStream(bytes)) {
        for (row in readAllAsSequence()) {
            for (value in row) sink.field(value)
            sink.endRow()
        }
    }
}

fun readCommonsCsv(bytes: ByteArray, sink: RowSink) {
    CSVFormat.RFC4180.parse(reader(bytes)).use { parser ->
        for (record in parser) {
            for (i in 0 until record.size()) sink.field(record.get(i))
            sink.endRow()
        }
    }
}

fun readFastCsv(bytes: ByteArray, sink: RowSink) {
    FastCsvReader.builder().ofCsvRecord(ByteArrayInputStream(bytes), Charsets.UTF_8).use { csv ->
        for (record in csv) {
            for (i in 0 until record.fieldCount) sink.field(record.getField(i))
            sink.endRow()
        }
    }
}

private val univocitySettings = CsvParserSettings().apply {
    format.setLineSeparator("\n")
    nullValue = ""
    emptyValue = ""
    ignoreLeadingWhitespaces = false
    ignoreTrailingWhitespaces = false
    maxCharsPerColumn = -1
}

fun readUnivocity(bytes: ByteArray, sink: RowSink) {
    val parser = UnivocityParser(univocitySettings)
    parser.beginParsing(reader(bytes))
    while (true) {
        val row = parser.parseNext() ?: break
        for (value in row) sink.field(value)
        sink.endRow()
    }
}

fun readJackson(bytes: ByteArray, sink: RowSink) {
    jacksonReader.readValues<List<String>>(ByteArrayInputStream(bytes)).use { rows ->
        for (row in rows) {
            for (value in row) sink.field(value)
            sink.endRow()
        }
    }
}

fun readOpenCsv(bytes: ByteArray, sink: RowSink) {
    CSVReaderBuilder(reader(bytes)).withCSVParser(RFC4180ParserBuilder().build()).build().use { csv ->
        while (true) {
            val row = csv.readNext() ?: break
            for (value in row) sink.field(value)
            sink.endRow()
        }
    }
}

fun readKotlinCsv2WithHeader(bytes: ByteArray, columns: List<String>, sink: RowSink) {
    kotlinCsv2.read(ByteArrayInputStream(bytes)) { rows ->
        for (row in rows.withHeader()) {
            for (column in columns) sink.field(row.getValue(column))
            sink.endRow()
        }
    }
}

fun readKotlinCsv1WithHeader(bytes: ByteArray, columns: List<String>, sink: RowSink) {
    kotlinCsv1.open(ByteArrayInputStream(bytes)) {
        for (row in readAllWithHeaderAsSequence()) {
            for (column in columns) sink.field(row.getValue(column))
            sink.endRow()
        }
    }
}

private val commonsCsvWithHeader = CSVFormat.RFC4180.builder().setHeader().setSkipHeaderRecord(true).get()

fun readCommonsCsvWithHeader(bytes: ByteArray, columns: List<String>, sink: RowSink) {
    commonsCsvWithHeader.parse(reader(bytes)).use { parser ->
        for (record in parser) {
            for (column in columns) sink.field(record.get(column))
            sink.endRow()
        }
    }
}

fun readFastCsvWithHeader(bytes: ByteArray, columns: List<String>, sink: RowSink) {
    FastCsvReader.builder().ofNamedCsvRecord(ByteArrayInputStream(bytes), Charsets.UTF_8).use { csv ->
        for (record in csv) {
            for (column in columns) sink.field(record.getField(column))
            sink.endRow()
        }
    }
}

private val univocityWithHeaderSettings = univocitySettings.clone().apply { isHeaderExtractionEnabled = true }

fun readUnivocityWithHeader(bytes: ByteArray, columns: List<String>, sink: RowSink) {
    val parser = UnivocityParser(univocityWithHeaderSettings)
    parser.beginParsing(reader(bytes))
    while (true) {
        val record = parser.parseNextRecord() ?: break
        for (column in columns) sink.field(record.getString(column))
        sink.endRow()
    }
}

fun readJacksonWithHeader(bytes: ByteArray, columns: List<String>, sink: RowSink) {
    jacksonHeaderReader.readValues<Map<String, String>>(ByteArrayInputStream(bytes)).use { rows ->
        for (row in rows) {
            for (column in columns) sink.field(row.getValue(column))
            sink.endRow()
        }
    }
}

fun readOpenCsvWithHeader(bytes: ByteArray, columns: List<String>, sink: RowSink) {
    CSVReaderHeaderAwareBuilder(reader(bytes)).withCSVParser(RFC4180ParserBuilder().build()).build().use { csv ->
        while (true) {
            val row = csv.readMap() ?: break
            for (column in columns) sink.field(row.getValue(column))
            sink.endRow()
        }
    }
}
