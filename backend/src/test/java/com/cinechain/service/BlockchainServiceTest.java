package com.cinechain.service;

import com.cinechain.dto.blockchain.ChainVerificationResult;
import com.cinechain.entity.BlockchainTransaction;
import com.cinechain.enums.TransactionType;
import com.cinechain.repository.BlockchainTransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BlockchainServiceTest {

    @Mock
    private BlockchainTransactionRepository transactionRepository;

    @InjectMocks
    private BlockchainService blockchainService;

    @Test
    void verifyChain_returnsValidForUnalteredChainedBlocks() {
        when(transactionRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(transactionRepository.save(any(BlockchainTransaction.class))).thenAnswer(inv -> {
            BlockchainTransaction tx = inv.getArgument(0);
            tx.setId(1L);
            return tx;
        });

        BlockchainTransaction b1 = blockchainService.recordTransaction(10L, 20L, TransactionType.TICKET_ISSUED, "{\"seat\":\"A1\"}");

        when(transactionRepository.findTopByOrderByIdDesc()).thenReturn(Optional.of(b1));
        when(transactionRepository.save(any(BlockchainTransaction.class))).thenAnswer(inv -> {
            BlockchainTransaction tx = inv.getArgument(0);
            tx.setId(2L);
            return tx;
        });

        BlockchainTransaction b2 = blockchainService.recordTransaction(10L, 20L, TransactionType.TICKET_VALIDATED, "{\"seat\":\"A1\"}");

        when(transactionRepository.findAllByOrderByIdAsc()).thenReturn(List.of(b1, b2));

        ChainVerificationResult result = blockchainService.verifyChain();
        assertTrue(result.isValid());
        assertEquals(2, result.getTotalBlocks());
        assertEquals(2, result.getChainedBlocks());
        assertTrue(result.getTamperedBlockIds().isEmpty());
        assertEquals("Chain Valid (0 Tampering)", result.getMessage());
    }

    @Test
    void verifyChain_detectsTamperedData() {
        when(transactionRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(transactionRepository.save(any(BlockchainTransaction.class))).thenAnswer(inv -> {
            BlockchainTransaction tx = inv.getArgument(0);
            tx.setId(1L);
            return tx;
        });

        BlockchainTransaction b1 = blockchainService.recordTransaction(10L, 20L, TransactionType.TICKET_ISSUED, "{\"seat\":\"A1\"}");
        // Simulate manual DB tampering
        b1.setData("{\"seat\":\"VIP99\"}");

        when(transactionRepository.findAllByOrderByIdAsc()).thenReturn(List.of(b1));

        ChainVerificationResult result = blockchainService.verifyChain();
        assertFalse(result.isValid());
        assertEquals(List.of(1L), result.getTamperedBlockIds());
    }
}
