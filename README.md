# Bank Management System

Modern Swing-based Bank Management System (Maven project).

## Requirements
- Java 17+ JDK
- Maven 3.6+

## Build (Maven)
```
mvn clean package
```

Fat JAR will be in `target/` as `bank-management-system-1.0.0-jar-with-dependencies.jar`.

Run:
```
java -jar target/bank-management-system-1.0.0-jar-with-dependencies.jar
```

## Or run without Maven (simple)
```
javac *.java
java BankingApp
```

## Persistence
- Default uses SQLite (`banking_data.db`) when `USE_DB = true` in `BankingApp.java`.
- To use file serialization, set `USE_DB = false` in `BankingApp.java`.

## Features
- Create, deposit, withdraw, transfer
- Close account, delete customer
- PIN-based login (SHA-256 hash)
- Export CSV and PDF (OpenPDF)
- Optional SQLite persistence (DBHelper)

