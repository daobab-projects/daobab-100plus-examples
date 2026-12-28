# daobab-100plus-examples

Over 100 Daobab ORM examples, ready to instant use.

Built for **Daobab 1.9.0**, Java 21 and Spring Boot 4.

## Before the first run
You need a JDK 21 or newer and Maven.

Daobab 1.9.0 is not in Maven Central yet (the latest version there is 1.8.1). Until it is, install it in your local
Maven repository from the sources of [daobab-core](https://github.com/daobab-projects/daobab-core), version 1.9.0
in its pom.xml:

    mvn install -DskipTests             # in the daobab-core directory

The version the examples use is the property `daobab.version` of the pom.xml.

## How to run?
A few ways:
1. Go to the specific example and run the main method inside the class.
2. Run a unit test: `mvn test`
3. Run DemoApplication to start the examples via http page http://localhost:9001/

The port is the key `server.port` of the application.properties file.

Along with application, a dedicated H2 database instance is created and fulfilled.

You may connect to the database browser right here: http://localhost:9001/h2

## Where to find what?
The examples are in `io.daobab.demo.example`:

| Package    | Examples                                                                                              |
|------------|-------------------------------------------------------------------------------------------------------|
| `part_a`   | the basics: selecting entities, fields and plates, where, order, limit, count                         |
| `part_b`   | insert, update, delete and replace by the primary key, composite keys, frozen queries, JSON           |
| `part_c`   | joins, group by and having, inner selects, transactions, native queries, in-memory and off-heap data  |
| `part_d`   | related entities, multi-entity targets, meta data, remote queries, transaction propagation            |
| `part_e`   | reusable queries, eager loading, embedded columns, optimistic concurrency, SQL injection protection   |
| `function` | the SQL functions                                                                                     |

Some features are shown as tests, in `src/test/java/io/daobab/demo`:

| Test                     | Shows                                                                       |
|--------------------------|-----------------------------------------------------------------------------|
| `InMemoryTargetTest`     | the queries, inserts, updates and deletes of Entities, on the heap          |
| `NonHeapTargetTest`      | the same on rows kept off the heap                                          |
| `MultiEntityTargetTest`  | several tables in one in-memory target, and their joins                     |
| `engine/*IT`             | the same entities and queries on five database engines                      |
| `QueryPerformanceTest`   | the times of a Java stream, Entities, Entities with indexes and NoHeap      |

## What is new in Daobab 1.9.0?
Version 1.8.3 was only a preview and has never been released; 1.9.0 replaces it. The examples did not need any change
in their code. What works differently than in the preview:

- **Order** - chained calls add up: `orderDescBy(a).orderAscBy(b)` orders by `a`, then by `b`.
  Before, the last call replaced the previous ones.
- **Entities and NoHeap** - insert, update and delete queries work on the in-memory and the off-heap data.
  They change the buffer only, not the database.
- **Multi-entity target** - joins, inserts, updates and deletes work on it.
- **Paging** - on Oracle 12c and later it is `fetch first n rows only` or `offset m rows fetch next n rows only`,
  after the order (`ROWNUM` remains for the older versions). MariaDB is recognised and speaks the MySQL dialect.
- **toSqlQuery()** of an insert, update or delete query returns the statement that is executed, not a select.
- **count(entity)** - `db.select(count(tabFilm)).findOne()` returns the number of rows, not null.
- **Access protector** - a column without rights of its own follows the rights of its entity.
- **Generator** - it writes TypeScript as well, and a failed reverse engineering throws a DaobabException.

## How to run the remote server examples?
The remote examples query the endpoint (/export/db) served by the running application itself, on the port it listens on.
Run them through DemoApplication or by their main method - both start the web server. The tests start it on a random port.

## How to run the examples on other database engines?
The tests in io.daobab.demo.engine run the same entities and queries on H2, PostgreSQL, MySQL, Oracle and Microsoft SQL Server.
Each engine but H2 starts in Docker (Testcontainers), so Docker has to be running. Without it, those tests are skipped.

    mvn verify                          # the unit tests, then the engine tests (*IT)
    mvn verify -Dit.test=PostgreSqlIT   # the unit tests, then one engine only

The images: postgres:17-alpine, mysql:8.4, gvenzl/oracle-free:23-slim-faststart (about 6.5 GB) and mcr.microsoft.com/mssql/server:2022-latest
(the test accepts the SQL Server license). The first run downloads them.

## How to run the performance tests?
QueryPerformanceTest (src/test/java/io/daobab/demo/performance) runs the same queries over the same films four ways:
a Java stream, Entities (the buffer on the heap), Entities with indexes and NoHeap (the rows off the heap). It checks
that the four give the same answer and logs the median times as a table. The default build skips it; run it with:

    mvn test -Pperformance
    mvn test -Pperformance -Dperf.copies=500 -Dperf.runs=20

perf.copies - the copies of the 1000 films of the database (100 by default), perf.warmup and perf.runs - the runs
before and the runs measured (3 and 10 by default).

## Running on a Mac or Linux?
By default, the project is designed to work within a Windows environment.
To change it, please modify the key **spring.datasource.url** into the application.properties file, so that the path would be correct.
Keep its MODE=MySQL part: some examples show MySQL statements (REPLACE INTO, INSERT ... ON DUPLICATE KEY UPDATE).

## Problems during the H2 startup?
Try to remove the previous h2 database file (C:/temp/daobab.mv.db by default).
The new one will be created. Most likely the previous version is not compatible anymore.

## Enjoy Daobab
For any information, please visit http://www.daobab.io
