package com.interview.bankapp.controller;

import com.interview.bankapp.model.Account;
import com.interview.bankapp.model.Transaction;
import com.interview.bankapp.service.AccountService;
import com.interview.bankapp.service.BulkTransferProcessor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * @RestController = @Controller + @ResponseBody combined.
 * It tells Spring: "every method's return value should be serialized
 * directly to the HTTP response body as JSON" (Spring uses the Jackson
 * library under the hood to convert Java objects <-> JSON automatically).
 *
 * @RequestMapping("/api/accounts") is the BASE PATH — every endpoint
 * below is relative to this, e.g. GET /api/accounts, POST /api/accounts/transfer
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final BulkTransferProcessor bulkTransferProcessor;

    public AccountController(AccountService accountService,
        BulkTransferProcessor bulkTransferProcessor) {
        this.accountService = accountService;
        this.bulkTransferProcessor = bulkTransferProcessor;
    }

    // POST /api/accounts  { "holderName": "Alice", "initialBalance": 1000 }
    @PostMapping
    public ResponseEntity<Account> createAccount(@RequestBody Map<String, Object> body) {
        String holderName = (String) body.get("holderName");
        BigDecimal initialBalance = new BigDecimal(body.get("initialBalance").toString());
        Account created = accountService.createAccount(holderName, initialBalance);
        // 201 CREATED is the correct REST status code for successful resource creation
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // GET /api/accounts
    @GetMapping
    public List<Account> getAllAccounts() {
        return accountService.getAllAccounts();
    }

    // GET /api/accounts/3   -> path variable {id} bound to Long id
    @GetMapping("/{id}")
    public Account getAccount(@PathVariable Long id) {
        return accountService.getAccount(id);
    }

    // GET /api/accounts/3/history
    @GetMapping("/{id}/history")
    public List<Transaction> getHistory(@PathVariable Long id) {
        return accountService.getHistory(id);
    }

    // POST /api/accounts/3/deposit  { "amount": 500 }
    @PostMapping("/{id}/deposit")
    public Account deposit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        return accountService.deposit(id, amount);
    }

    /**
     * POST /api/accounts/transfer
     * body: { "fromId": 1, "toId": 2, "amount": 250 }
     *
     * This is the endpoint that calls into our thread-safe locking logic
     * in AccountService.transfer(). Hit this twice quickly with curl/Postman
     * in two terminals to demonstrate to the interviewer that it's safe
     * under concurrent access.
     */
    @PostMapping("/transfer")
    public Transaction transfer(@RequestBody Map<String, Object> body) {
        Long fromId = Long.valueOf(body.get("fromId").toString());
        Long toId = Long.valueOf(body.get("toId").toString());
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        return accountService.transfer(fromId, toId, amount);
    }

    /**
     * POST /api/accounts/transfer/bulk
     * body: [ { "fromId":1, "toId":2, "amount":10 }, { "fromId":3, "toId":4, "amount":20 }, ... ]
     *
     * This is your MULTITHREADING DEMO endpoint. It fires all transfers
     * into the thread pool in BulkTransferProcessor and returns once
     * they've ALL finished, each with its own success/failure result.
     */
    @PostMapping("/transfer/bulk")
    public List<BulkTransferProcessor.TransferResult> transferBulk(
            @RequestBody List<Map<String, Object>> body) {

        List<BulkTransferProcessor.TransferRequest> requests = body.stream()
                .map(m -> new BulkTransferProcessor.TransferRequest(
                        Long.valueOf(m.get("fromId").toString()),
                        Long.valueOf(m.get("toId").toString()),
                        new BigDecimal(m.get("amount").toString())))
                .toList();

        return bulkTransferProcessor.processBatch(requests);
    }
}
