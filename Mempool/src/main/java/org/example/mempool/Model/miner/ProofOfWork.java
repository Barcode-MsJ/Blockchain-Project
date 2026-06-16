package org.example.mempool.Model.miner;


import org.example.mempool.Model.Blockchain.Block;
import org.example.mempool.Model.Blockchain.BlockHeader;
import org.example.mempool.Model.miner.MiningConfig;
import org.example.mempool.Utils.HashUtil;

public class ProofOfWork {

    public static MiningResult mineBlock(Block block, MiningConfig config) {
        BlockHeader header = block.getHeader();
        String targetPrefix = config.getTargetPrefix();

        long startTime = System.currentTimeMillis();
        int hashRate = 0;
        long startNonce = header.getNonce();

        if (config.isVerbose()) {
            System.out.printf("Starting mining with difficulty %d (target: %s...)%n",
                    config.getDifficulty(), targetPrefix);
        }

        while (header.getNonce() < config.getMaxNonce()) {
            String hash = header.calculateHash();
            hashRate++;

            if (hash.startsWith(targetPrefix)) {
                long endTime = System.currentTimeMillis();
                long elapsedTime = endTime - startTime;

                MiningResult result = new MiningResult(
                        true,
                        hash,
                        header.getNonce(),
                        elapsedTime,
                        hashRate / (elapsedTime / 1000.0),
                        "Mining successful"
                );

                if (config.isVerbose()) {
                    System.out.printf("Block mined! Hash: %s%n", hash);
                    System.out.printf("Nonce: %d, Time: %d ms, Hash rate: %.2f H/s%n",
                            header.getNonce(), elapsedTime, result.getHashRate());
                }

                return result;
            }

            header.setNonce(header.getNonce() + 1);

            if (config.isVerbose() && header.getNonce() % 10000 == 0) {
                System.out.printf("Attempts: %d, Current hash: %s...%n",
                        header.getNonce() - startNonce, hash.substring(0, 16));
            }
        }

        long endTime = System.currentTimeMillis();
        MiningResult result = new MiningResult(
                false,
                null,
                header.getNonce(),
                endTime - startTime,
                hashRate / ((endTime - startTime) / 1000.0),
                "Mining failed: reached max nonce"
        );

        if (config.isVerbose()) {
            System.err.println("Mining failed: Could not find valid hash");
        }

        return result;
    }

    public static boolean validateProof(Block block) {
        String hash = block.getHash();
        int difficulty = block.getHeader().getDifficulty();
        String targetPrefix = "0".repeat(difficulty);

        if (!hash.startsWith(targetPrefix)) {
            System.err.printf("Invalid proof: hash %s doesn't start with %s%n",
                    hash.substring(0, 16), targetPrefix);
            return false;
        }

        String calculatedHash = block.getHeader().calculateHash();
        if (!hash.equals(calculatedHash)) {
            System.err.println("Invalid proof: hash mismatch");
            return false;
        }

        return true;
    }

    public static int calculateDynamicDifficulty(int currentDifficulty,
                                                 long actualTime,
                                                 long targetTime) {
        if (actualTime < targetTime * 0.75) {
            return currentDifficulty + 1;
        } else if (actualTime > targetTime * 1.25) {
            return Math.max(1, currentDifficulty - 1);
        }
        return currentDifficulty;
    }

    public static MiningResult simulateMining(int difficulty, long durationMs) {
        String targetPrefix = "0".repeat(difficulty);
        long startTime = System.currentTimeMillis();
        long nonce = 0;
        int hashCount = 0;

        System.out.printf("Simulating mining with difficulty %d for %d ms%n",
                difficulty, durationMs);

        while (System.currentTimeMillis() - startTime < durationMs) {
            String fakeData = "test" + nonce;
            String hash = HashUtil.sha256(fakeData);
            hashCount++;
            nonce++;

            if (hash.startsWith(targetPrefix)) {
                break;
            }
        }

        long actualTime = System.currentTimeMillis() - startTime;
        double hashRate = hashCount / (actualTime / 1000.0);

        return new MiningResult(
                false,
                null,
                nonce,
                actualTime,
                hashRate,
                "Simulation completed"
        );
    }
}