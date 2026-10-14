package com.github.seecret1.invoice_service.repository;

import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.Operation;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CreditInvoiceRepository extends JpaRepository<CreditInvoice, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CreditInvoice c where c.id = :id")
    Optional<CreditInvoice> findByIdWithLock(String id);

    List<CreditInvoice> findByUserId(String userId);

    @Query("select c from CreditInvoice c where c.id = :id and c.deleted = false")
    Optional<CreditInvoice> findByIdNotDeleted(String id);

    @Query("select c from CreditInvoice c where c.creditId = :creditId and c.deleted = false")
    Optional<CreditInvoice> findByCreditIdNotDeleted(String creditId);

    @Query("select c from CreditInvoice c where c.userId = :userId and c.deleted = false")
    List<CreditInvoice> findByUserIdNotDeleted(String userId);

    @Query("select c from CreditInvoice c where c.deleted = false")
    Page<CreditInvoice> findAllNotDeleted(Pageable pageable);

    @Query("select c.operation from CreditInvoice c where c.id = :id and c.deleted = false and c.operation is not null")
    Page<Operation> findAllOperationsInInvoice(String id, Pageable pageable);

    boolean existsByInvoiceNumber(String invoiceNumber);

    boolean existsByCreditId(String creditId);
}
