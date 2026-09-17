package com.github.seecret1.invoice_service.repository;

import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.Operation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CreditInvoiceRepository extends JpaRepository<CreditInvoice, String> {

    @Query("select c from CreditInvoice c where c.id = :id and c.deleted = false")
    Optional<CreditInvoice> findByIdNotDeleted(String id);

    @Query("select c from CreditInvoice c where c.cardId = :cardId and c.deleted = false")
    Optional<CreditInvoice> findByCardIdNotDeleted(String cardId);

    @Query("select c from CreditInvoice c where c.userId = :userId and c.deleted = false")
    List<CreditInvoice> findByUserIdNotDeleted(String userId);

    @Query("select c from CreditInvoice c where c.deleted = false")
    Page<CreditInvoice> findAllNotDeleted(Pageable pageable);

    @Query("select c.operation from CreditInvoice c where c.id = :id and c.deleted = false and c.operation is not null")
    Page<Operation> findAllOperationsInInvoice(String id, Pageable pageable);

    boolean existsByInvoiceNumber(String invoiceNumber);

    boolean existsByCardId(String cardId);

    boolean existsByCreditId(String creditId);
}
