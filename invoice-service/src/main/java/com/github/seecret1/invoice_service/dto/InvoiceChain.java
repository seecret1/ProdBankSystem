package com.github.seecret1.invoice_service.dto;

import com.github.seecret1.invoice_service.entity.Invoice;

public record InvoiceChain(

        Invoice sourceInvoice,

        Invoice destinationInvoice

) { }
