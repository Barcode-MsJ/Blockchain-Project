package org.example.mempool.Model.miner;

public class MiningResult {
    private boolean success;
    private String hash;
    private long nonce;
    private long timeMs;
    private double hashRate;
    private String message;

    public MiningResult(boolean success, String hash, long nonce,
                        long timeMs, double hashRate, String message) {
        this.success = success;
        this.hash = hash;
        this.nonce = nonce;
        this.timeMs = timeMs;
        this.hashRate = hashRate;
        this.message = message;
    }

    public boolean isSuccess() { return success; }
    public String getHash() { return hash; }
    public long getNonce() { return nonce; }
    public long getTimeMs() { return timeMs; }
    public double getHashRate() { return hashRate; }
    public String getMessage() { return message; }

    public String getFormattedTime() {
        if (timeMs < 1000) {
            return timeMs + " ms";
        } else if (timeMs < 60000) {
            return String.format("%.2f seconds", timeMs / 1000.0);
        } else {
            long minutes = timeMs / 60000;
            long seconds = (timeMs % 60000) / 1000;
            return minutes + "m " + seconds + "s";
        }
    }

    public String getFormattedHashRate() {
        if (hashRate < 1000) {
            return String.format("%.2f H/s", hashRate);
        } else if (hashRate < 1000000) {
            return String.format("%.2f KH/s", hashRate / 1000);
        } else {
            return String.format("%.2f MH/s", hashRate / 1000000);
        }
    }

    @Override
    public String toString() {
        if (success) {
            return String.format(
                    "MiningResult{success=true, hash=%s, nonce=%d, time=%s, hashRate=%s}",
                    hash != null ? hash.substring(0, 16) + "..." : "null",
                    nonce,
                    getFormattedTime(),
                    getFormattedHashRate()
            );
        } else {
            return String.format(
                    "MiningResult{success=false, message='%s', time=%s}",
                    message,
                    getFormattedTime()
            );
        }
    }

    public String toJson() {
        return String.format(
                "{\"success\": %s, \"hash\": \"%s\", \"nonce\": %d, \"timeMs\": %d, " +
                        "\"hashRate\": %.2f, \"message\": \"%s\"}",
                success,
                hash != null ? hash : "",
                nonce,
                timeMs,
                hashRate,
                message
        );
    }
}