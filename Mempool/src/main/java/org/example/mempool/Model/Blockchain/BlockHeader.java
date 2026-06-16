package org.example.mempool.Model.Blockchain;

import org.example.mempool.Utils.HashUtil;

import java.time.Instant;

public class BlockHeader {
    private String version;
    private String prevBlockHash;
    private String merkleRoot;
    private long timestamp;
    private int difficulty;
    private long nonce;

    public BlockHeader() {
        this.version = "1.0";
        this.timestamp = Instant.now().getEpochSecond();
        this.difficulty = 5;
        this.nonce = 0;
    }

    public BlockHeader(String prevBlockHash, String merkleRoot, int difficulty) {
        this();
        this.prevBlockHash = prevBlockHash;
        this.merkleRoot = merkleRoot;
        this.difficulty = difficulty;
    }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getPrevBlockHash() { return prevBlockHash; }
    public void setPrevBlockHash(String prevBlockHash) { this.prevBlockHash = prevBlockHash; }

    public String getMerkleRoot() { return merkleRoot; }
    public void setMerkleRoot(String merkleRoot) { this.merkleRoot = merkleRoot; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getDifficulty() { return difficulty; }
    public void setDifficulty(int difficulty) { this.difficulty = difficulty; }

    public long getNonce() { return nonce; }
    public void setNonce(long nonce) { this.nonce = nonce; }

    public String calculateHash() {
        String data = version + prevBlockHash + merkleRoot + timestamp + difficulty + nonce;
        return HashUtil.sha256(data);
    }

    @Override
    public String toString() {
        return String.format(
                "BlockHeader{prevHash=%s, merkleRoot=%s, difficulty=%d, nonce=%d}",
                prevBlockHash != null ? prevBlockHash.substring(0, 8) + "..." : "null",
                merkleRoot != null ? merkleRoot.substring(0, 8) + "..." : "null",
                difficulty, nonce
        );
    }
}