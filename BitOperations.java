package com.example.mediaplayer;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;

public class BitOperations {
    public static byte getBit(byte val, int pos) {
        return (byte) ((val & (1 << pos)) >> pos);
    }

    public static byte[] getBytes(String val) {
        return val.getBytes(StandardCharsets.UTF_8);
    }

    public static String getString(byte[] array) {
        return new String(array, StandardCharsets.UTF_8);
    }

    public static byte[] intToByteArray(final int integer) {
        return BigInteger.valueOf(integer).toByteArray();
    }
}
