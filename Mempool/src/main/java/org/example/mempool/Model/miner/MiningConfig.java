package org.example.mempool.Model.miner;

public class MiningConfig {
    private int difficulty;
    private int maxNonce;
    private int blockSizeLimit;
    private double minFeeRate;
    private boolean verbose;

    public static final int DEFAULT_DIFFICULTY = 5;
    public static final int DEFAULT_MAX_NONCE = Integer.MAX_VALUE;
    public static final int DEFAULT_BLOCK_SIZE_LIMIT = 10000;
    public static final double DEFAULT_MIN_FEE_RATE = 0.0;

    public MiningConfig() {
        this.difficulty = DEFAULT_DIFFICULTY;
        this.maxNonce = DEFAULT_MAX_NONCE;
        this.blockSizeLimit = DEFAULT_BLOCK_SIZE_LIMIT;
        this.minFeeRate = DEFAULT_MIN_FEE_RATE;
        this.verbose = false;
    }

    public MiningConfig(int difficulty, int blockSizeLimit) {
        this();
        this.difficulty = difficulty;
        this.blockSizeLimit = blockSizeLimit;
    }

    public int getDifficulty() { return difficulty; }
    public void setDifficulty(int difficulty) {
        this.difficulty = difficulty;
    }

    public int getMaxNonce() { return maxNonce; }
    public void setMaxNonce(int maxNonce) { this.maxNonce = maxNonce; }

    public int getBlockSizeLimit() { return blockSizeLimit; }
    public void setBlockSizeLimit(int blockSizeLimit) {
        this.blockSizeLimit = blockSizeLimit;
    }

    public double getMinFeeRate() { return minFeeRate; }
    public void setMinFeeRate(double minFeeRate) {
        this.minFeeRate = minFeeRate;
    }

    public boolean isVerbose() { return verbose; }
    public void setVerbose(boolean verbose) { this.verbose = verbose; }

    public String getTargetPrefix() {
        return "0".repeat(difficulty);
    }

    @Override
    public String toString() {
        return String.format(
                "MiningConfig{difficulty=%d, blockSizeLimit=%d, minFeeRate=%.4f}",
                difficulty, blockSizeLimit, minFeeRate
        );
    }
}