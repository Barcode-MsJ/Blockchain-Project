package org.example.mempool.Model.Mempool;

public class TxInput {
    private String prevTxId;
    private int prevOutIndex;
    private String publicKey;
    private String signature;
    private double value;

    public TxInput() {}

    public TxInput(String prevTxId, int prevOutIndex, String publicKey, String signature, double value) {
        this.prevTxId = prevTxId;
        this.prevOutIndex = prevOutIndex;
        this.publicKey = publicKey;
        this.signature = signature;
        this.value = value;
    }

    public String getPrevTxId() { return prevTxId; }
    public void setPrevTxId(String prevTxId) { this.prevTxId = prevTxId; }

    public int getPrevOutIndex() { return prevOutIndex; }
    public void setPrevOutIndex(int prevOutIndex) { this.prevOutIndex = prevOutIndex; }

    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }

    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }

    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }
}