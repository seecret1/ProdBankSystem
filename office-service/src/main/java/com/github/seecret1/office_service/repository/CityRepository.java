package com.github.seecret1.office_service.repository;

import com.github.seecret1.office_service.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CityRepository extends JpaRepository<City, Long> {

    @Query(value = """
            SELECT city.*
            FROM office_bank.cities city
            JOIN office_bank.countries country ON country.id = city.country_id
            WHERE country.code = UPPER(:countryCode)
              AND LOWER(city.name) LIKE CONCAT('%', LOWER(:query), '%')
            ORDER BY city.name
            LIMIT 20
            """, nativeQuery = true)
    List<City> search(
            @Param("countryCode") String countryCode,
            @Param("query") String query
    );
}
