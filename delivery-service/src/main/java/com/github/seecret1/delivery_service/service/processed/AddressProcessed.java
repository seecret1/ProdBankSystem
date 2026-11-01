package com.github.seecret1.delivery_service.service.processed;

import com.github.seecret1.delivery_service.dto.address.AddressPair;
import com.github.seecret1.delivery_service.dto.address.AddressRequest;

public interface AddressProcessed {

    AddressPair processOriginalAndDestinationAddresses(AddressRequest originAddress, AddressRequest destinationAddress);
}
