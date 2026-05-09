package net.radicales.rdm6300;

import java.io.IOException;
import java.io.InputStream;

/**
 * Reads RDM6300 frames from an InputStream: keep reading until a 14-byte
 * buffer is full, then hand it to the decoder.
 *
 * Recovers from desync by hunting for the next STX byte.
 */
public final class Rdm6300Reader {

    private final InputStream in;
    private final Rdm6300Decoder.CardType cardType;
    private final byte[] frame = new byte[Rdm6300Decoder.FRAME_SIZE];

    public Rdm6300Reader(InputStream in, Rdm6300Decoder.CardType cardType) {
        this.in = in;
        this.cardType = cardType;
    }

    /**
     * Block until a complete, validated frame is read.
     * Returns null on end-of-stream.
     */
    public Rdm6300Decoder.Card readCard() throws IOException {
        while (true) {
            int b;
            do {
                b = in.read();
                if (b < 0) return null;
            } while ((byte) b != Rdm6300Decoder.STX);

            frame[0] = Rdm6300Decoder.STX;
            int pos = 1;
            while (pos < frame.length) {
                int n = in.read(frame, pos, frame.length - pos);
                if (n < 0) return null;
                pos += n;
            }

            Rdm6300Decoder.Card card = Rdm6300Decoder.decode(frame, cardType);
            if (card != null) return card;
            // bad frame — fall through and resync on next STX
        }
    }
}
