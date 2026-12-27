package app.presence;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.math.BigInteger;
import java.util.Arrays;
import android.util.Base64;
import java.nio.charset.StandardCharsets;

final class LocalAdb {

    private static final int CNXN = 0x4e584e43;
    private static final int AUTH = 0x48545541;
    private static final int OPEN = 0x4e45504f;
    private static final int OKAY = 0x59414b4f;
    private static final int WRTE = 0x45545257;
    private static final int CLSE = 0x45534c43;

    private static final byte[] EMPTY = new byte[0];

    private static final String COMMAND =
        "shell:cmd notification allow_listener " +
        "app.presence.tv/app.presence.Listener";

    interface Status {
        void update(String message);
    }

    private static final class Packet {
        int command, arg0, arg1;
        byte[] data;
    }

    private static byte[] string(String value) {
        return (value + "\0")
            .getBytes(StandardCharsets.UTF_8);
    }

    private static void send(
        OutputStream out, int command,
        int arg0, int arg1, byte[] data
    ) throws IOException {

        int checksum = 0;
        for(byte b : data) checksum += b & 255;

        ByteBuffer header = ByteBuffer.allocate(24)
            .order(ByteOrder.LITTLE_ENDIAN);

        header.putInt(command);
        header.putInt(arg0);
        header.putInt(arg1);
        header.putInt(data.length);
        header.putInt(checksum);
        header.putInt(command ^ -1);

        out.write(header.array());
        out.write(data);
        out.flush();
    }

    private static Packet read(DataInputStream in)
        throws IOException {

        byte[] header = new byte[24];
        in.readFully(header);

        ByteBuffer b = ByteBuffer.wrap(header)
            .order(ByteOrder.LITTLE_ENDIAN);

        Packet p = new Packet();

        p.command = b.getInt();
        p.arg0 = b.getInt();
        p.arg1 = b.getInt();

        int length = b.getInt();
        int checksum = b.getInt();
        int magic = b.getInt();

        if(magic != (p.command ^ -1)
            || length < 0 || length > 1048576)
            throw new IOException("Invalid ADB packet");

        p.data = new byte[length];
        in.readFully(p.data);

        int actual = 0;
        for(byte value : p.data)
            actual += value & 255;

        if(checksum != 0 && checksum != actual)
            throw new IOException("ADB checksum mismatch");

        return p;
    }

    private static byte[] littleEndian(
        BigInteger number, int size
    ) {
        byte[] source = number.toByteArray();
        byte[] result = new byte[size];

        for(int i=0; i<size && i<source.length; i++)
            result[i] = source[source.length-1-i];

        return result;
    }

    private static byte[] publicKey(KeyPair pair) {

        RSAPublicKey key =
            (RSAPublicKey)pair.getPublic();

        BigInteger n = key.getModulus();
        BigInteger base = BigInteger.ONE.shiftLeft(32);

        int n0inv = n.modInverse(base)
            .negate().mod(base).intValue();

        BigInteger rr = BigInteger.ONE
            .shiftLeft(4096).mod(n);

        ByteBuffer b = ByteBuffer.allocate(524)
            .order(ByteOrder.LITTLE_ENDIAN);

        b.putInt(64);
        b.putInt(n0inv);
        b.put(littleEndian(n,256));
        b.put(littleEndian(rr,256));
        b.putInt(key.getPublicExponent().intValue());

        return string(
            Base64.encodeToString(
                b.array(), Base64.NO_WRAP
            ) + " nuvio-presence@localhost"
        );
    }

    private static byte[] sign(
        KeyPair pair, byte[] token
    ) throws Exception {

        if(token.length != 20)
            throw new IOException("Invalid ADB token");

        byte[] prefix = {
            0x30,0x21,0x30,0x09,0x06,
            0x05,0x2b,0x0e,0x03,0x02,
            0x1a,0x05,0x00,0x04,0x14
        };

        Signature signature =
            Signature.getInstance("NONEwithRSA");

        signature.initSign(pair.getPrivate());
        signature.update(prefix);
        signature.update(token);

        return signature.sign();
    }

    static void grant(Status status) throws Exception {

        status.update("Preparing secure authorization...");

        KeyPairGenerator generator =
            KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();

        try(Socket socket = new Socket()) {

            status.update("Connecting to this TV...");

            socket.connect(
                new InetSocketAddress("127.0.0.1",5555),
                5000
            );

            socket.setSoTimeout(90000);

            DataInputStream in = new DataInputStream(
                socket.getInputStream()
            );

            OutputStream out = socket.getOutputStream();

            send(out,CNXN,0x01000000,4096,
                string("host::"));

            int attempts = 0;

            while(true) {

                Packet p = read(in);

                if(p.command == CNXN) break;

                if(p.command != AUTH || p.arg0 != 1)
                    throw new IOException(
                        "Unexpected ADB authorization response"
                    );

                if(attempts == 0) {

                    send(out,AUTH,2,0,
                        sign(pair,p.data));

                } else if(attempts == 1) {

                    status.update(
                        "Approve the Android debugging prompt"
                    );

                    send(out,AUTH,3,0,
                        publicKey(pair));

                } else {

                    throw new IOException(
                        "Debugging authorization rejected"
                    );
                }

                attempts++;
            }

            status.update("Enabling playback access...");

            socket.setSoTimeout(15000);

            send(out,OPEN,1,0,string(COMMAND));

            int remote = 0;

            ByteArrayOutputStream response =
                new ByteArrayOutputStream();

            while(true) {

                Packet p = read(in);

                if(p.command == OKAY) {

                    remote = p.arg0;

                } else if(p.command == WRTE) {

                    remote = p.arg0;

                    if(response.size()+p.data.length > 65536)
                        throw new IOException(
                            "Unexpected ADB response size"
                        );

                    response.write(p.data);

                    send(out,OKAY,1,remote,EMPTY);

                } else if(p.command == CLSE) {

                    send(out,CLSE,1,p.arg0,EMPTY);
                    break;

                } else {

                    throw new IOException(
                        "Unexpected ADB shell response"
                    );
                }
            }

            String output = new String(
                response.toByteArray(),
                StandardCharsets.UTF_8
            ).trim();

            if(!output.isEmpty())
                status.update(output);

            status.update("Checking playback permission...");
        }
    }

    private LocalAdb(){}
}
