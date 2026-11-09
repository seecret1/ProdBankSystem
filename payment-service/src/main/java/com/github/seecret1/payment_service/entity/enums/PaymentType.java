package com.github.seecret1.payment_service.entity.enums;

public enum PaymentType {

    CARD_PAYMENT, /// оплата картой в магазине

    WITHDRAWAL, /// снятие наличных

    TRANSFER, /// перевод между счетами

    CREDIT_PAYMENT, /// погашение кредита

    REFUND, /// возврат денег

    /// В данной версии нет реализации под эти типы оплаты
    CREDIT_INTEREST, /// начисление процентов по кредиту

    DEPOSIT, /// внесение денег на карту или счёт

    COMMISSION, /// банковская комиссия

    DEPOSIT_INTEREST /// начисление процентов по вкладу или накопительному счёту
}
