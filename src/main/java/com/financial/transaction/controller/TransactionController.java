package com.financial.transaction.controller;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.financial.transaction.dto.request.CreditRequest;
import com.financial.transaction.dto.request.DebitRequest;
import com.financial.transaction.dto.request.TransactionFilterRequest;
import com.financial.transaction.dto.request.TransferRequest;
import com.financial.transaction.dto.response.ErrorResponse;
import com.financial.transaction.dto.response.TransactionResponse;
import com.financial.transaction.entity.Transaction;
import com.financial.transaction.service.TransactionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Transaction Processing", description = "APIs for financial transactions")
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/debit")
    @Operation(summary = "Process debit transaction", description = "Debits money from an account")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Debit processed successfully",
            content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "403", description = "Fraud detection failed",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "409", description = "Duplicate transaction",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<TransactionResponse> processDebit(@Valid @RequestBody DebitRequest request) {
        log.info("POST /api/v1/transactions/debit - Transaction: {}", request.getTransactionId());
        TransactionResponse response = transactionService.processDebit(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/credit")
    @Operation(summary = "Process credit transaction", description = "Credits money to an account")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Credit processed successfully",
            content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "403", description = "Fraud detection failed",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "409", description = "Duplicate transaction",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<TransactionResponse> processCredit(@Valid @RequestBody CreditRequest request) {
        log.info("POST /api/v1/transactions/credit - Transaction: {}", request.getTransactionId());
        TransactionResponse response = transactionService.processCredit(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/transfer")
    @Operation(summary = "Process transfer transaction", description = "Transfers money between accounts")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Transfer processed successfully",
            content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "403", description = "Fraud detection failed",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "409", description = "Duplicate transaction",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<TransactionResponse> processTransfer(@Valid @RequestBody TransferRequest request) {
        log.info("POST /api/v1/transactions/transfer - Transaction: {}", request.getTransactionId());
        TransactionResponse response = transactionService.processTransfer(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{transactionId}")
    @Operation(summary = "Get transaction status", description = "Retrieves transaction details by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Transaction found",
            content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
        @ApiResponse(responseCode = "404", description = "Transaction not found",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<TransactionResponse> getTransaction(
            @Parameter(description = "Transaction ID", required = true)
            @PathVariable UUID transactionId) {
        log.info("GET /api/v1/transactions/{} - Fetch transaction", transactionId);
        TransactionResponse response = transactionService.getTransaction(transactionId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    @Operation(summary = "Get transaction history", description = "Retrieves transaction history with filters and pagination")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "History retrieved successfully",
            content = @Content(schema = @Schema(implementation = Page.class)))
    })
    public ResponseEntity<Page<TransactionResponse>> getTransactionHistory(
            @Parameter(description = "From Account ID") @RequestParam(required = false) UUID fromAccountId,
            @Parameter(description = "To Account ID") @RequestParam(required = false) UUID toAccountId,
            @Parameter(description = "Transaction Status") @RequestParam(required = false) String status,
            @Parameter(description = "Transaction Type") @RequestParam(required = false) String type,
            @Parameter(description = "Start Date") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @Parameter(description = "End Date") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @Parameter(description = "Page number") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort by") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction") @RequestParam(defaultValue = "DESC") String sortDirection) {
        
        log.info("GET /api/v1/transactions/history - Fetch transaction history");
        
        TransactionFilterRequest filter = TransactionFilterRequest.builder()
            .fromAccountId(fromAccountId)
            .toAccountId(toAccountId)
            .status(status != null ? Transaction.TransactionStatus.valueOf(status) : null)
            .type(type != null ? Transaction.TransactionType.valueOf(type) : null)
            .startDate(startDate)
            .endDate(endDate)
            .page(page)
            .size(size)
            .sortBy(sortBy)
            .sortDirection(sortDirection)
            .build();
        
        Page<TransactionResponse> response = transactionService.getTransactionHistory(filter);
        return ResponseEntity.ok(response);
    }
}