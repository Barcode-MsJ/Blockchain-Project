package org.example.mempool.Model.Blockchain;

import org.example.mempool.Utils.HashUtil;

import java.util.ArrayList;
import java.util.List;

public class MerkleTree {

    public static String calculateMerkleRoot(List<String> txHashes) {
        if (txHashes == null || txHashes.isEmpty()) {
            return HashUtil.sha256("");
        }

        List<String> currentLevel = new ArrayList<>(txHashes);

        while (currentLevel.size() > 1) {
            List<String> nextLevel = new ArrayList<>();

            for (int i = 0; i < currentLevel.size(); i += 2) {
                String left = currentLevel.get(i);
                String right = (i + 1 < currentLevel.size()) ? currentLevel.get(i + 1) : left;

                String combined = left + right;
                String hash = HashUtil.sha256(combined);
                nextLevel.add(hash);
            }

            currentLevel = nextLevel;
        }

        return currentLevel.get(0);
    }

    public static class TreeNode {
        private String hash;
        private TreeNode left;
        private TreeNode right;

        public TreeNode(String hash) {
            this.hash = hash;
        }

        public TreeNode(String hash, TreeNode left, TreeNode right) {
            this.hash = hash;
            this.left = left;
            this.right = right;
        }

        public String getHash() { return hash; }
        public TreeNode getLeft() { return left; }
        public TreeNode getRight() { return right; }

        @Override
        public String toString() {
            return hash.substring(0, 8) + "...";
        }
    }

    public static TreeNode buildMerkleTree(List<String> txHashes) {
        if (txHashes == null || txHashes.isEmpty()) {
            return new TreeNode(HashUtil.sha256(""));
        }

        List<TreeNode> currentLevel = new ArrayList<>();
        for (String hash : txHashes) {
            currentLevel.add(new TreeNode(hash));
        }

        while (currentLevel.size() > 1) {
            List<TreeNode> nextLevel = new ArrayList<>();

            for (int i = 0; i < currentLevel.size(); i += 2) {
                TreeNode left = currentLevel.get(i);
                TreeNode right = (i + 1 < currentLevel.size()) ? currentLevel.get(i + 1) : left;

                String combined = left.getHash() + right.getHash();
                String parentHash = HashUtil.sha256(combined);
                TreeNode parent = new TreeNode(parentHash, left, right);
                nextLevel.add(parent);
            }

            currentLevel = nextLevel;
        }

        return currentLevel.get(0);
    }

    public static List<String> generateMerkleProof(List<String> txHashes, String targetHash) {
        List<String> proof = new ArrayList<>();

        if (txHashes == null || !txHashes.contains(targetHash)) {
            return proof;
        }

        List<String> currentLevel = new ArrayList<>(txHashes);
        int targetIndex = txHashes.indexOf(targetHash);

        while (currentLevel.size() > 1) {
            List<String> nextLevel = new ArrayList<>();

            for (int i = 0; i < currentLevel.size(); i += 2) {
                String left = currentLevel.get(i);
                String right = (i + 1 < currentLevel.size()) ? currentLevel.get(i + 1) : left;

                if (i == targetIndex || i + 1 == targetIndex) {
                    if (i == targetIndex) {
                        proof.add(right);
                    } else {
                        proof.add(left);
                    }
                }

                String combined = left + right;
                String hash = HashUtil.sha256(combined);
                nextLevel.add(hash);
            }

            targetIndex /= 2;
            currentLevel = nextLevel;
        }

        return proof;
    }

    public static boolean verifyMerkleProof(String targetHash, List<String> proof, String merkleRoot) {
        String currentHash = targetHash;

        for (String sibling : proof) {
            if (currentHash.compareTo(sibling) < 0) {
                currentHash = HashUtil.sha256(currentHash + sibling);
            } else {
                currentHash = HashUtil.sha256(sibling + currentHash);
            }
        }

        return currentHash.equals(merkleRoot);
    }

    public static void printMerkleTree(TreeNode root) {
        printMerkleTree(root, 0);
    }

    private static void printMerkleTree(TreeNode node, int depth) {
        if (node == null) return;

        String indent = "  ".repeat(depth);
        System.out.println(indent + node);

        if (node.getLeft() != null || node.getRight() != null) {
            printMerkleTree(node.getLeft(), depth + 1);
            printMerkleTree(node.getRight(), depth + 1);
        }
    }
}