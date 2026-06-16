package org.example.mempool.Model.Mempool;

public class TxOutput {
    private double value;
    private String publicKey;

    public TxOutput() {}

    public TxOutput(double value, String publicKey) {
        this.value = value;
        this.publicKey = publicKey;
    }

    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }

    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }
}