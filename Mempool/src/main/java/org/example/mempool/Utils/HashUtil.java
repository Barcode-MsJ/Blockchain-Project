package org.example.mempool.Utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class HashUtil {

    public static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            return bytesToHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }


    public static String calculateBlockHash(String prevHash, String merkleRoot,
                                            long timestamp, int difficulty, long nonce) {
        String data = prevHash + merkleRoot + timestamp + difficulty + nonce;
        return sha256(data);
    }

    public static boolean isValidHash(String hash, int difficulty) {
        String target = "0".repeat(difficulty);
        return hash.startsWith(target);
    }
}