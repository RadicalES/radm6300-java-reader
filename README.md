# RDM6300 Reader (Java)

A small JDK 17 library and CLI for reading RFID tags from an
[RDM6300](https://www.electrodragon.com/w/RDM6300) 125 kHz reader over a
serial port. Useful as a standalone tester or as an embeddable decoder for
JVM applications that need RFID input.

The decoder validates each frame against the RDM6300 protocol checksum
(`version XOR data[0..3]`) before emitting a card id, in both `SHORT`
(32-bit data) and `LONG` (40-bit version+data) modes.

## Requirements

- JDK 17
- Maven 3.8+
- Read access to the serial device (e.g. add your user to the `dialout`
  group on Debian/Ubuntu, or run with appropriate permissions)

## Build

```bash
mvn package
```

Output: `target/rdm6300-reader.jar` — a shaded jar that includes
[jSerialComm](https://fazecast.github.io/jSerialComm/) so it runs without
extra classpath setup.

## Run

```bash
java -jar target/rdm6300-reader.jar -t /dev/ttyS0 -b 9600 -c SHORT -f "[CARD]:%s"
```

Each successfully decoded card is written to stdout, one per line, formatted
through `String.format(format, cardId)`. Bad frames are silently dropped and
the reader resyncs on the next STX byte.

### Options

| flag | meaning                                                         | default |
|------|-----------------------------------------------------------------|---------|
| `-t` | TTY device path (required)                                      | —       |
| `-b` | baud rate (1200, 2400, 4800, 9600, 19200, 38400, 57600, 115200) | 9600    |
| `-c` | `SHORT` (32-bit data id) or `LONG` (40-bit version+data)        | `SHORT` |
| `-f` | printf-style output format (single `%s` arg)                    | `%s`    |

## RDM6300 frame format

The reader emits a fixed-length 14-byte ASCII frame at 9600 8N1:

```
 byte:  0   1 2   3 4 5 6 7 8 9 10  11 12  13
       STX |VV| | D D D D D D D D | | C C | ETX
       0x02  ^^^^ ^^^^^^^^^^^^^^^^^ ^^^^^   0x03
            version    data (4B)   checksum
            (1B/2hex)  (4B/8hex)   (1B/2hex)
```

Checksum: `version XOR data[0] XOR data[1] XOR data[2] XOR data[3]`.

## Layout

```
.
├── pom.xml
├── README.md
└── src/main/java/net/radicales/rdm6300/
    ├── Rdm6300Decoder.java                — pure decode/validate, no I/O
    ├── Rdm6300Reader.java                 — streaming frame reader, resyncs on STX
    └── Main.java                          — CLI; opens the serial port via jSerialComm
```

## Programmatic use

The decoder has no I/O coupling, so it composes with any `InputStream`:

```java
import net.radicales.rdm6300.Rdm6300Decoder;
import net.radicales.rdm6300.Rdm6300Reader;

try (InputStream in = openMyStream()) {
    var reader = new Rdm6300Reader(in, Rdm6300Decoder.CardType.SHORT);
    Rdm6300Decoder.Card card;
    while ((card = reader.readCard()) != null) {
        System.out.println("got card " + card.id());
    }
}
```

For unit tests or replay, feed `Rdm6300Decoder.decode(byte[], CardType)` a
14-byte buffer directly — it returns `null` on a malformed frame or bad
checksum and a `Card` record on success.
