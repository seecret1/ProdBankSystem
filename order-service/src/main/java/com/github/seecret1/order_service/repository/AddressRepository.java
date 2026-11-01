package com.github.seecret1.order_service.repository;

import com.github.seecret1.order_service.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, String> {
    Optional<Address> findFirstByCountry_CodeAndCityAndAddressAndZipCodeAndDeletedFalseOrderByIdAsc(
            String countryCode, String city, String address, String zipCode);
}
