# Kotlin (JVM) CSV パーサー比較

Kotlin から使える CSV パーサー 7 つを、**読み込み速度**、**依存の重さ**、**Kotlin からの書き味**で比べる。

| ライブラリ | 依存 | 最新版の公開 |
|---|---|---|
| kotlin-csv 2.x | `com.jsoizo:kotlin-csv-jvm:2.1.0` | 2026-11 |
| kotlin-csv 1.x | `com.github.doyaaaaaken:kotlin-csv-jvm:1.10.0` | 2024-08（旧グループ ID。リポジトリは jsoizo/kotlin-csv に移転） |
| Apache Commons CSV | `org.apache.commons:commons-csv:1.14.1` | 2025-07 |
| FastCSV | `de.siegmar:fastcsv:4.4.1` | 2026-11 |
| univocity-parsers | `com.univocity:univocity-parsers:2.9.1` | **2021-01 以降リリースなし** |
| Jackson CSV | `com.fasterxml.jackson.dataformat:jackson-dataformat-csv:2.23.0` | 2026-11 |
| OpenCSV | `com.opencsv:opencsv:5.12.0` | 2025-07 |

## 結論

- **基本は FastCSV。** 特殊文字なしのデータでは最速、カンマ・改行・クォート入りでは univocity と誤差の範囲で並ぶ。依存ゼロ（100 KB）で一番軽く、更新も続いている。
- **データクラスへの変換まで任せたいなら Jackson CSV。** 7 つの中で唯一、ヘッダー名から Kotlin のデータクラスへの変換と型変換（`"30"` → `Int`）を自動でやれる（OpenCSV と univocity の bean 変換は、データクラスには引数なしコンストラクタがないため失敗する）。速度も、ヘッダー名で列を引く読み方で FastCSV の 1.4〜1.9 倍程度に収まる（データクラスへの変換そのものは測っていない）。ただし依存は一番重い（kotlin-reflect 込みで 5.7 MB）ので、すでに Jackson を使っているプロジェクト向き。
- **Kotlin らしい API や Multiplatform が欲しいなら kotlin-csv 2.x。** 速度は FastCSV の約 2〜3 倍遅いが、Commons CSV と同程度。
- **kotlin-csv 1.x は乗り換えを勧める。** FastCSV の 13〜14 倍遅く、割り当てメモリも最大。2.x でパーサーが作り直され、速度は約 5〜7 倍改善している。
- **書き味は、単純な読み込みではほぼ差がない。** どれも 3〜5 行で書ける。差が出るのは既定値の落とし穴（OpenCSV のバックスラッシュ、univocity の空欄 → `null`）と、データクラスへの自動変換の有無（Jackson のみ）。
- **univocity は速いが新規採用は勧めない。** 2021 年以降リリースがない（Apache Spark は今も 2.9.1 に依存している）。

## 速度

### 結果

20 万行 × 10 列の CSV をメモリ上から読み、全フィールドを `String` として取り出すまでの時間。小さいほど速い。

**特殊文字なし**（28.7 MB）

| ライブラリ | ms/op | ± | FastCSV 比 | 割り当て MB/op |
|---|---:|---:|---:|---:|
| FastCSV | 45.8 | 1.8 | 1.0 | 131 |
| univocity | 53.2 | 3.7 | 1.2 | 126 |
| Jackson CSV | 89.2 | 3.3 | 1.9 | 136 |
| OpenCSV | 90.9 | 1.8 | 2.0 | 184 |
| kotlin-csv 2.x | 137.9 | 8.9 | 3.0 | 193 |
| Commons CSV | 139.7 | 5.1 | 3.1 | 134 |
| kotlin-csv 1.x | 641.3 | 17.1 | 14.0 | 438 |

**カンマ・改行・ダブルクォート・日本語入り**（33.6 MB、約 36% のフィールドがクォート付き）

| ライブラリ | ms/op | ± | FastCSV 比 | 割り当て MB/op |
|---|---:|---:|---:|---:|
| univocity | 99.0 | 3.3 | 1.0 | 143 |
| FastCSV | 100.3 | 7.6 | 1.0 | 148 |
| Jackson CSV | 119.2 | 12.0 | 1.2 | 152 |
| kotlin-csv 2.x | 182.1 | 19.0 | 1.8 | 210 |
| Commons CSV | 197.8 | 3.0 | 2.0 | 151 |
| OpenCSV | 314.7 | 10.4 | 3.1 | 571 |
| kotlin-csv 1.x | 1295.3 | 72.4 | 12.9 | 1370 |

- `±` は JMH が出す 99.9% 信頼区間の半幅。univocity と FastCSV の差はこの範囲に収まっている。
- OpenCSV は特殊文字なしでは中位だが、クォート入りでは 3.5 倍遅くなり、割り当ても 3 倍に増える。
- 生データは [`results/2026-11-30-read.json`](results/2026-11-30-read.json)。

### ヘッダー付きで読む

同じ CSV を各ライブラリのヘッダー API で読み、1 行ごとに 10 列すべてを列名で引いて `String` として取り出すまでの時間。「書き味」のサンプルと同じ読み方。

**特殊文字なし**

| ライブラリ | ms/op | ± | FastCSV 比 | 割り当て MB/op | ヘッダーなし比 |
|---|---:|---:|---:|---:|---:|
| FastCSV | 67.9 | 3.0 | 1.0 | 131 | 1.48 |
| univocity | 87.9 | 7.4 | 1.3 | 138 | 1.65 |
| OpenCSV | 111.1 | 18.3 | 1.6 | 293 | 1.22 |
| Jackson CSV | 130.7 | 9.9 | 1.9 | 227 | 1.47 |
| Commons CSV | 188.1 | 136.4 | 2.8 | 134 | 1.35 |
| kotlin-csv 2.x | 202.6 | 30.7 | 3.0 | 307 | 1.47 |
| kotlin-csv 1.x | 749.3 | 72.7 | 11.0 | 609 | 1.17 |

**カンマ・改行・ダブルクォート・日本語入り**

| ライブラリ | ms/op | ± | FastCSV 比 | 割り当て MB/op | ヘッダーなし比 |
|---|---:|---:|---:|---:|---:|
| FastCSV | 122.5 | 11.6 | 1.0 | 148 | 1.22 |
| univocity | 134.3 | 17.9 | 1.1 | 154 | 1.36 |
| Jackson CSV | 166.7 | 67.7 | 1.4 | 243 | 1.40 |
| Commons CSV | 218.9 | 41.5 | 1.8 | 151 | 1.11 |
| kotlin-csv 2.x | 237.6 | 21.3 | 1.9 | 323 | 1.30 |
| OpenCSV | 344.7 | 21.5 | 2.8 | 673 | 1.10 |
| kotlin-csv 1.x | 1332.1 | 55.2 | 10.9 | 1542 | 1.03 |

- 順位はヘッダーなしとほぼ同じで、FastCSV が最速。どのライブラリも 1.0〜1.7 倍ほど遅くなる。
- 行ごとに `Map` を作るライブラリ（Jackson、kotlin-csv、OpenCSV）は割り当てが 1.1〜1.7 倍に増える。FastCSV、univocity、Commons CSV は 1.1 倍以内に収まる。
- 「ヘッダーなし比」は上の表との比で、別の回に測った値どうしを割っている。回ごとの揺れも含まれる。
- Commons CSV（特殊文字なし）と Jackson CSV（特殊文字入り）は、計測の途中で 1〜2 回だけ遅い回があり、`±` が大きい（Commons CSV は 160 ms 前後の回が続いた中に 243 ms と 206 ms の回、Jackson CSV は 155 ms 前後の中に 195 ms と 172 ms の回）。
- 生データは [`results/2026-11-30-read-with-header.json`](results/2026-11-30-read-with-header.json)。

### 測り方

- ベンチ本体は [`src/jmh/kotlin/csvbench/ReadBenchmark.kt`](src/jmh/kotlin/csvbench/ReadBenchmark.kt)、各ライブラリの読み方は [`src/main/kotlin/csvbench/Parsers.kt`](src/main/kotlin/csvbench/Parsers.kt)。
- データは [`DataGenerator`](src/main/kotlin/csvbench/DataGenerator.kt) が固定シードでメモリ上（`ByteArray`）に生成する。ディスクの速さは結果に含まれない。
- 読んだフィールドは 1 つずつ JMH の `Blackhole` に渡し、全ライブラリが全フィールドを実際に `String` にする。
- 入力は、`InputStream` を受け取れるライブラリ（kotlin-csv、FastCSV、Jackson）にはそのまま渡し、それ以外（Commons CSV、univocity、OpenCSV）には `InputStreamReader(UTF_8)` で包んで渡す。バイト→文字の変換を自前で持つライブラリはその分有利になるが、実際の利用でも同じ差が出るので、ライブラリの性能の一部として扱う。
- 全ライブラリの読み取り結果が RFC 4180 どおりに揃うよう、既定値を次のように合わせている。
  - OpenCSV: 既定の `CSVParser` はバックスラッシュをエスケープとして扱う（`C:\dir\file` が `C:dirfile` になる）ので、`RFC4180Parser` を使う。
  - univocity: 既定では空フィールドを `null` にする（`a,,"",d` が `[a, null, null, d]`）ので、`nullValue` と `emptyValue` を `""` にする。長いフィールド用に `maxCharsPerColumn = -1` にする。
- ヘッダー付きでは、kotlin-csv は `withHeader()` / `readAllWithHeaderAsSequence()`、Commons CSV は `setHeader()` + `setSkipHeaderRecord(true)`、FastCSV は `ofNamedCsvRecord`、univocity は `isHeaderExtractionEnabled` + `parseNextRecord()`、Jackson は `Map<String, String>` + `CsvSchema.emptySchema().withHeader()`、OpenCSV は `CSVReaderHeaderAware`（`RFC4180Parser` 付き）を使う。
- 揃えた結果が正しいことは [`LibraryReadTest`](src/test/kotlin/csvbench/LibraryReadTest.kt) で確かめている。

### 環境と限界

- MacBook Pro（Apple M1 Pro, arm64）、OpenJDK 19.0.2（LTS ではない）、Kotlin 2.4.21、JMH 1.37。
- JMH: AverageTime、fork 1、ウォームアップ 3 回 + 計測 5 回（各 10 秒）、`-Xmx2g`、`gc` プロファイラ。fork が 1 回なので、JIT の当たり外れによる揺れは残る。
- データは人工的なもの。クォートの割合、1 行の長さ、マルチバイト文字の量が大きく違う実データでは順位が変わりうる。
- 日本語は 2 つ目のデータにしか入っていない。2 つのデータの差には、クォート処理の分に加えて UTF-8 マルチバイトの変換の分も混ざる。
- 測ったのは読み込みだけ。書き込みは測っていない。

## 依存の重さ

各ライブラリを単独で依存に入れたときに、推移的に入る jar。Kotlin プロジェクトなら必ず入る `kotlin-stdlib` と `org.jetbrains:annotations` は除いている。`./gradlew dependencySizes` で出せる。

| ライブラリ | jar 数 | 合計サイズ | 入るもの |
|---|---:|---:|---|
| FastCSV | 1 | 100 KB | 本体のみ |
| univocity | 1 | 436 KB | 本体のみ |
| Commons CSV | 3 | 976 KB | commons-io, commons-codec |
| kotlin-csv 1.x | 2 | 1,531 KB | kotlinx-coroutines-core 1.5.2 |
| kotlin-csv 2.x | 4 | 1,715 KB | kotlinx-coroutines-core, kotlinx-io |
| OpenCSV | 7 | 2,941 KB | commons-lang3, commons-text, commons-beanutils, commons-collections（3.x と 4.x の両方）, commons-logging |
| Jackson CSV（+ Kotlin module） | 6 | 5,712 KB | jackson-core, jackson-databind, jackson-annotations, kotlin-reflect（3,009 KB） |

- FastCSV と univocity は依存ゼロ。
- kotlin-csv は 1.x も 2.x も、サイズのほとんどが kotlinx-coroutines-core（約 1.4 MB）。
- Jackson はデータクラスへの自動変換と引き換えに一番重い。半分以上は `jackson-module-kotlin` が連れてくる kotlin-reflect で、Kotlin module なしなら 4 jar・2,454 KB。すでに Jackson を使っているプロジェクトなら、追加は jackson-dataformat-csv（107 KB）程度で済む。
- OpenCSV は CSV を読むだけでも commons 系を 6 つ連れてくる。

## 書き味

ヘッダー付き CSV を `data class Person(val name: String, val age: Int)` のリストにするコードで比べる。コードは [`src/main/kotlin/csvbench/samples/HeaderSamples.kt`](src/main/kotlin/csvbench/samples/HeaderSamples.kt) にあり、[`HeaderSamplesTest`](src/test/kotlin/csvbench/samples/HeaderSamplesTest.kt) で全部動くことを確かめている。

### kotlin-csv 2.x

```kotlin
csvReader().read(input) { rows ->
    rows.withHeader().map { Person(it.getValue("name"), it.getValue("age").toInt()) }.toList()
}
```

- Kotlin で書かれた DSL。行は `Sequence` で遅延的に流れ、ラムダの中で消費する形。`read(stream) { }` は渡したストリームを閉じないので、閉じるのは呼び出し側（ファイルを渡す `readFromFile` は閉じる）。
- ヘッダー付きは `withHeader()` で `Map<String, String>` になる。データクラスへの変換と型変換は自分で書く。
- Kotlin Multiplatform 対応（kotlinx-io の `Source` も受け取れる）。依存に kotlinx-coroutines と kotlinx-io が入る。
- 1.x とは API が違うので、乗り換えにはコードの書き換えが要る。

### kotlin-csv 1.x

```kotlin
csvReader().open(input) {
    readAllWithHeaderAsSequence().map { Person(it.getValue("name"), it.getValue("age").toInt()) }.toList()
}
```

- 書き味は 2.x とほぼ同じ。ただ、速度とメモリは 7 つの中で最も悪い。

### Apache Commons CSV

```kotlin
CSVFormat.RFC4180.builder().setHeader().setSkipHeaderRecord(true).get()
    .parse(InputStreamReader(input, Charsets.UTF_8))
    .use { parser -> parser.map { Person(it["name"], it["age"].toInt()) } }
```

- `CSVParser` が `Iterable` なので Kotlin の `map` がそのまま使え、`record["name"]` で値を取れる。
- ヘッダーを使うには `setHeader()` と `setSkipHeaderRecord(true)` の 2 つが要り、少し冗長。`Reader` しか受け取らないので `InputStreamReader` で包む必要がある。
- 依存に commons-io と commons-codec が入る。

### FastCSV

```kotlin
CsvReader.builder().ofNamedCsvRecord(input).use { csv ->
    csv.map { Person(it.getField("name"), it.getField("age").toInt()) }
}
```

- Java 製だが `Iterable` + `Closeable` なので、Kotlin の `use` と `map` で素直に書ける。`InputStream` も `Path` もそのまま受け取る。
- データクラスへの変換と型変換は自分で書く。
- 依存ゼロ。

### univocity-parsers

```kotlin
val settings = CsvParserSettings().apply { isHeaderExtractionEnabled = true }
UnivocityParser(settings).parseAllRecords(input, Charsets.UTF_8)
    .map { Person(it.getString("name"), it.getInt("age")) }
```

- `getInt("age")` のように型付きで取り出せる。bean への自動変換（`BeanListProcessor`）もあるが、引数なしコンストラクタが要り、データクラスに使うと `Unable to instantiate class` で失敗する。
- 設定は可変オブジェクトのセッターで、項目が多い。既定では空フィールドが `null` になる。Java の戻り値は Kotlin では platform type（`String!`）なので、`null` がコンパイル時に検出されない。
- 依存ゼロだが、2021 年以降リリースがない。

### Jackson CSV

```kotlin
CsvMapper().registerKotlinModule()
    .readerFor(Person::class.java)
    .with(CsvSchema.emptySchema().withHeader())
    .readValues<Person>(input)
    .use { it.readAll() }
```

- ヘッダー名からデータクラスへの変換と、`"30"` → `Int` の型変換を自動でやる。データクラスを手の変換なしで作れたのは 7 つの中でこれだけ。
- `jackson-module-kotlin` が必要。依存に jackson-databind と kotlin-reflect が入る。
- Jackson の Schema や Feature の作法を知らないと、最初は書きにくい。

### OpenCSV

```kotlin
CSVReaderHeaderAware(InputStreamReader(input, Charsets.UTF_8)).use { csv ->
    generateSequence { csv.readMap() }
        .map { Person(it.getValue("name"), it.getValue("age").toInt()) }
        .toList()
}
```

- `readMap()` を `null` が返るまで呼ぶ、Java 流の書き方になる。
- bean への自動変換（`CsvToBean`）もあるが、引数なしコンストラクタが要り、データクラスに使うと `NoSuchMethodException: Person.<init>()` で失敗する。
- 既定のパーサーが RFC 4180 と違う（バックスラッシュをエスケープとして扱う）ので、気づかずに使うとデータが壊れる。
- 依存に commons-lang3、commons-text、commons-beanutils、commons-collections などが入る。

## 実行方法

```sh
./gradlew test   # ライブラリの振る舞いのテストと、書き味サンプルのテスト
./gradlew jmh    # ベンチマーク（ヘッダーなし・ヘッダー付きで約 40 分）。結果は build/results/jmh/results.json
./gradlew dependencySizes  # ライブラリごとの推移的な依存と jar サイズ
```
