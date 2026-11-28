package org.delcom.ifs25039springbootcashflow.adapter.ai;

import org.delcom.ifs25039springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IFinanceAiService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Stub AI deterministik untuk unit test: satu transaksi per baris / dipisah titik koma. */
public class InMemoryFinanceAiService implements IFinanceAiService {

    private static final Pattern AMOUNT = Pattern.compile("(\\d+)\\s*(juta|jt|ribu|rb|k)?");
    private static final List<String> INCOME_WORDS =
            List.of("gaji", "terima", "pemasukan", "bonus", "untung", "income");

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        List<AiGeneratedTransaction> result = new ArrayList<>();
        for (String line : prompt.split("[\\n;]+")) {
            String text = line.trim();
            if (text.isEmpty()) {
                continue;
            }
            Matcher matcher = AMOUNT.matcher(text.replace(".", ""));
            if (!matcher.find()) {
                continue;
            }
            long amount = Long.parseLong(matcher.group(1)) * multiplier(matcher.group(2));
            if (amount <= 0) {
                continue;
            }
            String lower = text.toLowerCase(Locale.ROOT);
            TransactionType type = INCOME_WORDS.stream().anyMatch(lower::contains)
                    ? TransactionType.INCOME : TransactionType.EXPENSE;
            result.add(new AiGeneratedTransaction(text, amount, type));
        }
        return result;
    }

    private static long multiplier(String unit) {
        if (unit == null) {
            return 1;
        }
        return switch (unit) {
            case "juta", "jt" -> 1_000_000L;
            default -> 1_000L; // ribu, rb, k
        };
    }
}
