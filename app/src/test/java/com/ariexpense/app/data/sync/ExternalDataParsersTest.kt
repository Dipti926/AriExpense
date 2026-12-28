package com.ariexpense.app.data.sync

import com.ariexpense.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalDataParsersTest {

    @Test
    fun parseCsvToSnapshot_importsCashewFormatCorrectly() {
        val cashewCsv = """
            account,amount,currency,title,note,date,income,type,category name,subcategory name,color,icon,emoji
            HDFC Bank,-485.50,INR,"Swiggy, Lunch",Office meal,2026-12-20 13:15:00.000,false,,Food & Dining,Takeout,#F6D096,utensils,
            HDFC Bank,92500,INR,December Salary,Payroll,2026-12-01 10:00:00.000,true,,Salary,,#8EC18B,payments,
            UPI Wallet,-1200,INR,Blinkit,Groceries,2026-12-21 19:20:00.000,false,,Groceries,,#8EC18B,basket,
        """.trimIndent()

        val (snapshot, summary) = ExternalDataParsers.parseCsvToSnapshot(cashewCsv, now = 1000L)

        assertEquals("Cashew CSV", summary.sourceFormat)
        assertEquals(3, summary.transactionsImported)
        assertEquals(2, summary.accountsImported)
        assertEquals(3, snapshot.transactions.size)

        val salary = snapshot.transactions.first { it.title == "December Salary" }
        assertEquals(TransactionType.INCOME.name, salary.type)
        assertEquals(92500.0, salary.amount, 0.01)

        val swiggy = snapshot.transactions.first { it.title == "Swiggy, Lunch" }
        assertEquals(TransactionType.EXPENSE.name, swiggy.type)
        assertEquals(485.50, swiggy.amount, 0.01)
        assertTrue(swiggy.notes.contains("Takeout"))

        val hdfc = snapshot.accounts.first { it.name == "HDFC Bank" }
        assertEquals(92500.0 - 485.50, hdfc.currentBalance, 0.01)
    }

    @Test
    fun parseSqlDumpToSnapshot_importsCashewTablesCorrectly() {
        val sqlDump = """
            INSERT INTO wallets (wallet_pk, name, colour) VALUES ('w1', 'SBI Savings', '#8EC18B');
            INSERT INTO categories (category_pk, name, income, colour) VALUES ('c1', 'Food', 0, '#F6D096'), ('c2', 'Salary', 1, '#A7D8A4');
            INSERT INTO transactions (transaction_pk, name, amount, note, date_created, income, wallet_fk, category_fk) VALUES
              ('t1', 'Coffee Shop', -250.0, 'Morning latte', 1734700000, 0, 'w1', 'c1'),
              ('t2', 'Freelance Payout', 15000.0, 'Client invoice', 1734750000, 1, 'w1', 'c2');
            INSERT INTO budgets (budget_pk, amount, category_fks) VALUES ('b1', 40000.0, NULL);
        """.trimIndent()

        val (snapshot, summary) = ExternalDataParsers.parseSqlDumpToSnapshot(sqlDump, now = 2000L)

        assertEquals(2, summary.transactionsImported)
        assertEquals(1, summary.accountsImported)
        assertEquals(2, summary.categoriesImported)
        assertEquals(1, summary.budgetsImported)
        assertEquals(14750.0, snapshot.accounts.first().currentBalance, 0.01)
    }

    @Test
    fun parseCsvToSnapshot_handlesCashewAmountUnpaidHeader() {
        val csv = """
            account,amount,amount unpaid,currency,title,note,date,income,type,category name,subcategory name,color,icon,emoji
            Bank,-1500,0,INR,Electricity Bill,Monthly bill,2026-12-28 10:00:00.000,false,,Housing & Bills,,#9AC5F4,home,
            Bank,50000,0,INR,Salary,Dec Payroll,2026-12-01 09:00:00.000,true,,Salary,,#A7D8A4,payments,
        """.trimIndent()

        val (snapshot, summary) = ExternalDataParsers.parseCsvToSnapshot(csv, now = 3000L)
        assertEquals("Cashew CSV", summary.sourceFormat)
        assertEquals(2, summary.transactionsImported)
        assertEquals(1, summary.accountsImported)
        assertEquals(48500.0, snapshot.accounts.first().currentBalance, 0.01)
    }

    @Test
    fun parseWorthFlowJsonToSnapshot_importsAssetsLiabilitiesAndMonthlySnapshots() {
        val worthFlowJson = """
            {
              "categories": [
                { "id": "savings", "name": "Savings & cash", "type": "asset", "bucket": "Liquid" },
                { "id": "fd", "name": "FD \/ RD", "type": "asset", "bucket": "Liquid" },
                { "id": "mfeq", "name": "Equity mutual funds", "type": "asset", "bucket": "Market" },
                { "id": "epf", "name": "EPF", "type": "asset", "bucket": "Retirement" },
                { "id": "card", "name": "Credit card due", "type": "liability" },
                { "id": "otherliab", "name": "Other liabilities", "type": "liability" }
              ],
              "settings": { "currency": "INR", "accent": "gold" },
              "snapshots": {
                "2026-11": {
                  "values": { "card": 10000, "epf": 238155, "fd": 166000, "mfeq": 47682, "otherliab": 22000, "savings": 65337 },
                  "notes": {},
                  "note": ""
                },
                "2026-12": {
                  "values": { "epf": 230000, "fd": 160000, "mfeq": 48710, "otherliab": 20000, "savings": 86000 },
                  "notes": {},
                  "note": ""
                }
              }
            }
        """.trimIndent()

        assertTrue(ExternalDataParsers.isWorthFlowJson(worthFlowJson))
        val (snapshot, summary) = ExternalDataParsers.parseWorthFlowJsonToSnapshot(worthFlowJson, now = 5000L)

        assertEquals("WorthFlow JSON", summary.sourceFormat)
        assertEquals(6, summary.wealthItemsImported)
        assertEquals(11, summary.wealthSnapshotsImported)
        assertEquals(4, snapshot.wealthItems.count { it.bucketType == "ASSET" })
        assertEquals(2, snapshot.wealthItems.count { it.bucketType == "LIABILITY" })

        val decSnaps = snapshot.wealthSnapshots.filter { it.monthKey == "2026-12" }
        val itemBucket = snapshot.wealthItems.associateBy({ it.id }, { it.bucketType })
        val decAssets = decSnaps.filter { itemBucket[it.wealthItemId] == "ASSET" }.sumOf { it.value }
        val decLiabs = decSnaps.filter { itemBucket[it.wealthItemId] == "LIABILITY" }.sumOf { it.value }
        assertEquals(524710.0, decAssets, 0.01)
        assertEquals(20000.0, decLiabs, 0.01)
        assertEquals(504710.0, decAssets - decLiabs, 0.01)
    }
}
