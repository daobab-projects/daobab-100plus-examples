#daobab-100plus-examples

Over 100 Daobab ORM examples, ready to instant use.

Built for Daobab 1.8.3, Java 21 and Spring Boot 4.

#How to run?
A few ways:
1. Go to the specific example and run the main method inside the class.
2. Run a unit test
3. Run DemoApplication to start the examples via http page http://localhost:9000/

Along with application, a dedicated H2 database instance is created and fulfilled.

You may connect to the database browser right here: http://localhost:9000/h2

#How to run the remote server examples?
The remote examples query the endpoint (/export/db) served by the running application itself, on the port it listens on.
Run them through DemoApplication or by their main method - both start the web server. The tests start it on a random port.

#How to run the examples on other database engines?
The tests in io.daobab.demo.engine run the same entities and queries on H2, PostgreSQL, MySQL, Oracle and Microsoft SQL Server.
Each engine but H2 starts in Docker (Testcontainers), so Docker has to be running. Without it, those tests are skipped.

    mvn verify                          # the unit tests, then the engine tests (*IT)
    mvn verify -Dit.test=PostgreSqlIT   # one engine only

The images: postgres:17-alpine, mysql:8.4, gvenzl/oracle-free:23-slim-faststart (about 6.5 GB) and mcr.microsoft.com/mssql/server:2022-latest
(the test accepts the SQL Server license). The first run downloads them.

#Running on a Mac or Linux?
By default, the project is designed to work withing a Windows environment.
To change it, please modify the key <b>spring.datasource.url</b> into the application.properties file, so that the path would be correct.
Keep its MODE=MySQL part: some examples show MySQL statements (REPLACE INTO, INSERT ... ON DUPLICATE KEY UPDATE).

#Problems during the H2 startup?
Try to remove the previous h2 database file (C:/temp/daobab/daobab.mv.db by default).
The new one will be created. Most likely the previous version is not compatible anymore.

#Enjoy Daobab
For any information, please visit http://www.daobab.io

#How to run the performance tests?
QueryPerformanceTest (src/test/java/io/daobab/demo/performance) runs the same queries over the same films four ways:
a Java stream, Entities (the buffer on the heap), Entities with indexes and NoHeap (the rows off the heap). It checks
that the four give the same answer and logs the median times as a table. The default build skips it; run it with:

    mvn test -Pperformance
    mvn test -Pperformance -Dperf.copies=500 -Dperf.runs=20

perf.copies - the copies of the 1000 films of the database (100 by default), perf.warmup and perf.runs - the runs
before and the runs measured (3 and 10 by default).

