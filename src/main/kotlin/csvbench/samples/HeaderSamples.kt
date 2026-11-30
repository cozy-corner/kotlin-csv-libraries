package csvbench.samples

import com.fasterxml.jackson.dataformat.csv.CsvMapper
import com.fasterxml.jackson.dataformat.csv.CsvSchema
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.jsoizo.kotlincsv.reader.read
import com.jsoizo.kotlincsv.reader.withHeader
import com.opencsv.CSVReaderHeaderAware
import com.univocity.parsers.csv.CsvParserSettings
import org.apache.commons.csv.CSVFormat
import java.io.InputStream
import java.io.InputStreamReader
import com.github.doyaaaaaken.kotlincsv.dsl.csvReader as csvReaderV1
import com.jsoizo.kotlincsv.csvReader as csvReaderV2
import com.univocity.parsers.csv.CsvParser as UnivocityParser
import de.siegmar.fastcsv.reader.CsvReader as FastCsvReader

data class Person(val name: String, val age: Int)

fun kotlinCsv2(input: InputStream): List<Person> =
    csvReaderV2().read(input) { rows ->
        rows.withHeader().map { Person(it.getValue("name"), it.getValue("age").toInt()) }.toList()
    }

fun kotlinCsv1(input: InputStream): List<Person> =
    csvReaderV1().open(input) {
        readAllWithHeaderAsSequence().map { Person(it.getValue("name"), it.getValue("age").toInt()) }.toList()
    }

fun commonsCsv(input: InputStream): List<Person> =
    CSVFormat.RFC4180.builder().setHeader().setSkipHeaderRecord(true).get()
        .parse(InputStreamReader(input, Charsets.UTF_8))
        .use { parser -> parser.map { Person(it["name"], it["age"].toInt()) } }

fun fastCsv(input: InputStream): List<Person> =
    FastCsvReader.builder().ofNamedCsvRecord(input).use { csv ->
        csv.map { Person(it.getField("name"), it.getField("age").toInt()) }
    }

fun univocity(input: InputStream): List<Person> {
    val settings = CsvParserSettings().apply { isHeaderExtractionEnabled = true }
    return UnivocityParser(settings).parseAllRecords(input, Charsets.UTF_8)
        .map { Person(it.getString("name"), it.getInt("age")) }
}

fun jackson(input: InputStream): List<Person> =
    CsvMapper().registerKotlinModule()
        .readerFor(Person::class.java)
        .with(CsvSchema.emptySchema().withHeader())
        .readValues<Person>(input)
        .use { it.readAll() }

fun openCsv(input: InputStream): List<Person> =
    CSVReaderHeaderAware(InputStreamReader(input, Charsets.UTF_8)).use { csv ->
        generateSequence { csv.readMap() }
            .map { Person(it.getValue("name"), it.getValue("age").toInt()) }
            .toList()
    }
