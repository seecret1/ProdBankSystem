package com.github.seecret1.cardservice.repository;

import com.github.seecret1.cardservice.entity.Card;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

import static org.assertj.core.api.Assertions.assertThat;

class CardNumberSequenceTest {

    @Test
    void shouldExecuteNativeSequenceQueryThroughSpringDataAndHibernate() {
        // Exercise the real JPA query path: a mocked repository cannot catch
        // binary incompatibility between Spring Data and Hibernate.
        var configuration = new Configuration()
                .addAnnotatedClass(Card.class)
                .setProperty("hibernate.connection.driver_class", "org.h2.Driver")
                .setProperty("hibernate.connection.url",
                        "jdbc:h2:mem:card_sequence;MODE=PostgreSQL")
                .setProperty("hibernate.hbm2ddl.auto", "none");

        try (var factory = configuration.buildSessionFactory();
             var session = factory.openSession()) {
            session.doWork(connection -> {
                try (var statement = connection.createStatement()) {
                    statement.execute("CREATE SCHEMA card_bank");
                    statement.execute("CREATE SEQUENCE card_bank.card_number_seq START WITH 1");
                }
            });

            var repository = new JpaRepositoryFactory(session).getRepository(CardRepository.class);

            assertThat(repository.nextCardNumberSequenceValue()).isEqualTo(1L);
            assertThat(repository.nextCardNumberSequenceValue()).isEqualTo(2L);
        }
    }
}
