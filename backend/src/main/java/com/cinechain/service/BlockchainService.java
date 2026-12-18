package com.cinechain.service;

import com.cinechain.dto.blockchain.ChainVerificationResult;
import com.cinechain.entity.BlockchainTransaction;
import com.cinechain.enums.TransactionType;
import com.cinechain.repository.BlockchainTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Slf4j
public class BlockchainService {

    private final BlockchainTransactionRepository transactionRepository;

    private static final String GENESIS_HASH = "0x" + "0".repeat(64);

    @Transactional
    public BlockchainTransaction recordTransaction(Long ticketId, Long bookingId, TransactionType type, String data) {
        long timestamp = System.currentTimeMillis();
        String previousHash = transactionRepository.findTopByOrderByIdDesc()
                .map(BlockchainTransaction::getTransactionHash)
                .orElse(GENESIS_HASH);

        String txHash = computeBlockHash(previousHash, ticketId, bookingId, type, data, timestamp);

        long fakeBlockNumber = ThreadLocalRandom.current().nextLong(1_000_000L, 9_999_999L);
        long gasUsed = ThreadLocalRandom.current().nextLong(21_000L, 50_000L);

        BlockchainTransaction transaction = BlockchainTransaction.builder()
                .transactionHash(txHash)
                .previousHash(previousHash)
                .recordTimestamp(timestamp)
                .ticketId(ticketId)
                .bookingId(bookingId)
                .type(type)
                .status("CONFIRMED")
                .blockNumber(fakeBlockNumber)
                .gasUsed(gasUsed)
                .data(data)
                .confirmedAt(LocalDateTime.now())
                .build();

        BlockchainTransaction saved = transactionRepository.save(transaction);
        log.info("Recorded blockchain transaction hash={} type={} ticketId={}", txHash, type, ticketId);
        return saved;
    }

    public ChainVerificationResult verifyChain() {
        List<BlockchainTransaction> blocks = transactionRepository.findAllByOrderByIdAsc();
        List<Long> tamperedIds = new ArrayList<>();
        int chainedBlocks = 0;
        int legacyBlocks = 0;
        String expectedPrevHash = null;

        for (BlockchainTransaction tx : blocks) {
            if (tx.getPreviousHash() != null && tx.getRecordTimestamp() != null) {
                chainedBlocks++;
                if (expectedPrevHash != null && !expectedPrevHash.equals(tx.getPreviousHash())) {
                    tamperedIds.add(tx.getId());
                } else {
                    String recomputed = computeBlockHash(
                            tx.getPreviousHash(),
                            tx.getTicketId(),
                            tx.getBookingId(),
                            tx.getType(),
                            tx.getData(),
                            tx.getRecordTimestamp()
                    );
                    if (!recomputed.equals(tx.getTransactionHash())) {
                        tamperedIds.add(tx.getId());
                    }
                }
            } else {
                legacyBlocks++;
                String h = tx.getTransactionHash();
                if (h == null || !h.matches("^0x[0-9a-fA-F]{64}$")) {
                    tamperedIds.add(tx.getId());
                }
            }
            expectedPrevHash = tx.getTransactionHash();
        }

        boolean valid = tamperedIds.isEmpty();
        String message = valid
                ? "Chain Valid (0 Tampering)"
                : "Tampering detected in " + tamperedIds.size() + " block(s)";

        return ChainVerificationResult.builder()
                .valid(valid)
                .totalBlocks(blocks.size())
                .chainedBlocks(chainedBlocks)
                .legacyBlocks(legacyBlocks)
                .tamperedBlockIds(tamperedIds)
                .message(message)
                .verifiedAt(LocalDateTime.now())
                .build();
    }

    private String computeBlockHash(String previousHash, Long ticketId, Long bookingId, TransactionType type, String data, long timestamp) {
        String safeData = data != null ? data : "";
        String raw = String.format("%s|ticket:%s|booking:%s|type:%s|data:%s|ts:%d",
                previousHash, ticketId, bookingId, type, safeData, timestamp);
        return "0x" + sha256(raw);
    }

    public Page<BlockchainTransaction> getAllTransactions(Pageable pageable) {
        return transactionRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public List<BlockchainTransaction> getTransactionsByTicket(Long ticketId) {
        return transactionRepository.findByTicketId(ticketId);
    }

    public List<BlockchainTransaction> getTransactionsByBooking(Long bookingId) {
        return transactionRepository.findByBookingId(bookingId);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
