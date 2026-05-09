package net.radicales.rdm6300;

import com.fazecast.jSerialComm.SerialPort;

import java.io.InputStream;

/**
 * CLI: -t <tty> -b <baud> -c <LONG|SHORT> -f <format>.
 * Prints each successfully decoded card to stdout, formatted via -f (default "%s").
 */
public final class Main {

    public static void main(String[] args) {
        String tty = null;
        int baud = 9600;
        Rdm6300Decoder.CardType cardType = Rdm6300Decoder.CardType.SHORT;
        String format = "%s";

        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            String v = (i + 1 < args.length) ? args[i + 1] : null;
            switch (a) {
                case "-t" -> { tty = v; i++; }
                case "-b" -> { baud = Integer.parseInt(v); i++; }
                case "-c" -> { cardType = "LONG".equalsIgnoreCase(v)
                                ? Rdm6300Decoder.CardType.LONG
                                : Rdm6300Decoder.CardType.SHORT; i++; }
                case "-f" -> { format = v; i++; }
                default  -> usageAndExit("unknown option: " + a);
            }
        }
        if (tty == null) usageAndExit("missing -t <tty device>");

        SerialPort port = SerialPort.getCommPort(tty);
        port.setComPortParameters(baud, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_BLOCKING, 0, 0);

        if (!port.openPort()) {
            System.err.println("failed to open " + tty);
            System.exit(1);
        }

        try (InputStream in = port.getInputStream()) {
            Rdm6300Reader reader = new Rdm6300Reader(in, cardType);
            Rdm6300Decoder.Card card;
            while ((card = reader.readCard()) != null) {
                System.out.println(String.format(format, card.toString()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(2);
        } finally {
            port.closePort();
        }
    }

    private static void usageAndExit(String msg) {
        System.err.println("error: " + msg);
        System.err.println("usage: rdm6300-reader -t <tty> [-b <baud>] [-c LONG|SHORT] [-f <format>]");
        System.exit(2);
    }
}
