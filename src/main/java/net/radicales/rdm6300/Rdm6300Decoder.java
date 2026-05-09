package net.radicales.rdm6300;

/**
 * Decoder for the 14-byte ASCII frame emitted by an RDM6300 125 kHz RFID reader.
 *
 * Frame layout:
 *   byte 0      : 0x02 (STX)
 *   bytes 1..2  : version    (1 byte, 2 hex chars)
 *   bytes 3..10 : data       (4 bytes, 8 hex chars)
 *   bytes 11..12: checksum   (1 byte, 2 hex chars)
 *   byte 13     : 0x03 (ETX)
 *
 * Protocol checksum: version XOR data[0] XOR data[1] XOR data[2] XOR data[3].
 */
public final class Rdm6300Decoder {

    public static final int FRAME_SIZE = 14;
    public static final byte STX = 0x02;
    public static final byte ETX = 0x03;

    public enum CardType { SHORT, LONG }

    public record Card(long id, CardType type) {
        @Override public String toString() { return Long.toUnsignedString(id); }
    }

    private Rdm6300Decoder() {}

    /**
     * Decode a single 14-byte frame. Returns null if the frame is malformed
     * or the checksum is invalid.
     *
     * @param frame    14-byte buffer in wire order
     * @param cardType SHORT returns the 32-bit data id; LONG includes the version byte in the high bits
     */
    public static Card decode(byte[] frame, CardType cardType) {
        if (frame == null || frame.length < FRAME_SIZE) return null;
        if (frame[0] != STX || frame[FRAME_SIZE - 1] != ETX) return null;

        try {
            int version = Integer.parseInt(ascii(frame, 1, 2), 16);
            long data   = Long.parseLong(ascii(frame, 3, 8), 16);
            int chk     = Integer.parseInt(ascii(frame, 11, 2), 16);

            int calc = version & 0xFF;
            for (int i = 0; i < 32; i += 8) {
                calc ^= (int) ((data >> i) & 0xFF);
            }
            if ((calc & 0xFF) != (chk & 0xFF)) return null;

            long id = (cardType == CardType.LONG)
                    ? (((long) (version & 0xFF)) << 32) | (data & 0xFFFFFFFFL)
                    : (data & 0xFFFFFFFFL);

            return new Card(id, cardType);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String ascii(byte[] buf, int off, int len) {
        return new String(buf, off, len, java.nio.charset.StandardCharsets.US_ASCII);
    }
}
