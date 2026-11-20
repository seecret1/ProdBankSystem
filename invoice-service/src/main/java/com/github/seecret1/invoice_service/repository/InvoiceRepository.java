package com.github.seecret1.invoice_service.repository;

import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id and i.deleted = false")
    Optional<Invoice> findByIdForUpdate(String id);

    @Query("select i from Invoice i where i.id = :id and i.deleted = false")
    Optional<Invoice> findByIdNotDeleted(String id);

    List<Invoice> findByUserIdAndDeletedFalse(String userId);

    @Query("select c from CardInvoice c where c.deleted = false and c.status = 'ACTIVE'")
    Page<CardInvoice> findAllActiveCards(Pageable pageable);

    boolean existsByInvoiceNumber(String invoiceNumber);

    Optional<Invoice> findByInvoiceNumberAndDeletedFalse(String invoiceNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CardInvoice c " +
            "where c.userId = :userId and c.currency = :currency and c.deleted = false order by c.id")
    List<CardInvoice> findCardInvoicesForPrimaryUpdate(String userId, String currency);

    @Query("select (count(c) > 0) from CardInvoice c where c.userId = :userId and c.currency = :currency " +
            "and c.primaryAccount = true and c.deleted = false")
    boolean existsPrimaryCardInvoice(String userId, String currency);
}
