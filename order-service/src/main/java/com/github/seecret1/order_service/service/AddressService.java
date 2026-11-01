package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.address.AddressRequest;
import com.github.seecret1.order_service.entity.Address;

public interface AddressService {

    Address findOrCreate(AddressRequest request);
}
