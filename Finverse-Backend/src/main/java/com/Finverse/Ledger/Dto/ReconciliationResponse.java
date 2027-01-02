package com.Finverse.Ledger.Dto;

import java.util.List;

public class ReconciliationResponse {

    private int totalTransactionsChecked;
    private int matchedTransactions;
    private
    int mismatchedTransactions;
    private int missingLedgerTransactions;
    private List<ReconciliationItemResponse> transactionResults;

    public int getTotalTransactionsChecked() {
        return totalTransactionsChecked;
    }

    public void setTotalTransactionsChecked(int totalTransactionsChecked) {
        this.totalTransactionsChecked = totalTransactionsChecked;
    }

    public int getMatchedTransactions() {
        return matchedTransactions;
    }

    public void setMatchedTransactions(int matchedTransactions) {
        this.matchedTransactions = matchedTransactions;
    }

    public int getMismatchedTransactions() {
        return mismatchedTransactions;
    }

    public void setMismatchedTransactions(int mismatchedTransactions) {
        this.mismatchedTransactions = mismatchedTransactions;
    }

    public int getMissingLedgerTransactions() {
        return missingLedgerTransactions;
    }

    public void setMissingLedgerTransactions(int missingLedgerTransactions) {
        this.missingLedgerTransactions = missingLedgerTransactions;
    }

    public List<ReconciliationItemResponse> getTransactionResults() {
        return transactionResults;
    }

    public void setTransactionResults(List<ReconciliationItemResponse> transactionResults) {
        this.transactionResults = transactionResults;
    }

}