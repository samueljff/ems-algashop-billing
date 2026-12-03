package com.fonseca.algashop.billing.domain.model.creditcard;

import com.fonseca.algashop.billing.domain.model.DomainEntityNotFoundException;

public class CreditCardNotFoundException extends DomainEntityNotFoundException {
    public CreditCardNotFoundException(String creditCardId) {
        super(creditCardId);
    }
}
