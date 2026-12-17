# JavaShopServiceExtended

Eine Java-Konsolenanwendung, die Bestellungen aus einer Textdatei verarbeitet
und den Lagerbestand prüft. Beim Start stehen vier Beispielprodukte mit je
zehn Einheiten zur Verfügung.

[![Java CI with Maven](https://github.com/mbahri-dev/JavaShopServiceExtended/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/mbahri-dev/JavaShopServiceExtended/actions/workflows/maven.yml)

## Funktionen

- Bestellungen mit einer UUID anlegen und Produktmengen vom Lagerbestand abbuchen
- Dezimalmengen verarbeiten und Bestellungen mit zu geringem Bestand ablehnen
- Bestellstatus setzen, Bestellungen nach Status filtern und die älteste Bestellung je Status ermitteln
- Bestellungen mit eingerückten Produktdetails und dem Bestellzeitpunkt in deutscher Ortszeit ausgeben

Die Anwendung verwaltet ihre Bestellungen und Lagerbestände im Arbeitsspeicher.

## Voraussetzungen

- JDK 25 und Maven

## Programm starten

Öffne das Projekt in IntelliJ IDEA als Maven-Projekt. Starte
[`Main.java`](src/main/java/Main.java) über das grüne Dreieck neben der
`main`-Methode. Verwende den Projektordner als Arbeitsverzeichnis, damit `Main`
die [`transactions.txt`](transactions.txt) neben `pom.xml` findet.

In PowerShell kannst du das Programm im Projektordner kompilieren und starten.

```powershell
mvn compile
java -cp target/classes Main
```

## Transaktionsdatei

`Main` führt die Befehle aus [`transactions.txt`](transactions.txt) in der
Reihenfolge der Datei aus. Jede Zeile enthält einen Befehl.

| Befehl | Wirkung |
| --- | --- |
| `addOrder <Alias> <Produkt-ID> ...` | Legt eine Bestellung mit dem Status `PROCESSING` an. Mengen wie `1:1.5` bestellen 1,5 Einheiten von Produkt `1`. Eine Produkt-ID ohne Mengenangabe steht für eine Einheit. |
| `setStatus <Alias> <Status>` | Setzt den Status der Bestellung mit diesem Alias. Möglich sind `PROCESSING`, `IN_DELIVERY` und `COMPLETED`. |
| `printOrders` | Gibt alle Bestellungen aus. |

## Beispiel

```text
addOrder A 1:1.5 2:2 3:0.75
addOrder B 4:0.5 1
addOrder C 2:1 3:1.25
setStatus A COMPLETED
printOrders
```

Die Beispieldatei legt drei Bestellungen an, setzt `A` auf `COMPLETED` und gibt
alle drei Bestellungen aus.

## Build und Tests

```powershell
mvn test
```
