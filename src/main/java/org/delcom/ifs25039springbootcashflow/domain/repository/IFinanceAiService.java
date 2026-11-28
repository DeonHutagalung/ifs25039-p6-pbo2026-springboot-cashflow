package org.delcom.ifs25039springbootcashflow.domain.repository;

import org.delcom.ifs25039springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;

import java.util.List;

/** Port AI: ubah catatan keuangan bebas menjadi daftar transaksi terstruktur. */
public interface IFinanceAiService {

    List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException;
}
