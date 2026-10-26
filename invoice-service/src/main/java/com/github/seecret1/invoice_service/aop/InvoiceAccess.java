package com.github.seecret1.invoice_service.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface InvoiceAccess {

    InvoiceResource resource() default InvoiceResource.INVOICE_ID;

    AccessMode mode();

    int idArgument() default 0;
}
