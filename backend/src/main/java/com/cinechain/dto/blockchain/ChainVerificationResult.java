package com.cinechain.dto.blockchain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChainVerificationResult {
    private boolean valid;
    private int totalBlocks;
    private int chainedBlocks;
    private int legacyBlocks;
    private List<Long> tamperedBlockIds;
    private String message;
    private LocalDateTime verifiedAt;
}
