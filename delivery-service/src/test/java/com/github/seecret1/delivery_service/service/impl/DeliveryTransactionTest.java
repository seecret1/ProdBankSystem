package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.client.UserServiceClient;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.mapper.CourierMapper;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import com.github.seecret1.delivery_service.service.DeliveryService;
import com.github.seecret1.delivery_service.service.DeliveryNotificationService;
import com.github.seecret1.delivery_service.service.processed.impl.AddressProcessedImpl;
import com.github.seecret1.delivery_service.service.processed.impl.RecipientProcessedImpl;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Exercises both service transaction proxies and a real commit, without Kafka or discovery. */
class DeliveryTransactionTest {

    @Test
    void commitsNotCourierDeliveryAndRejectedResultWhenNoCourierIsAvailable() {
        try (var context = new AnnotationConfigApplicationContext(Config.class)) {
            var jdbc = context.getBean(JdbcTemplate.class);
            jdbc.execute("create table saved_delivery (status varchar(32))");
            var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
            var recipient = DeliveryTestDataFactory.defaultRecipient();
            var delivery = DeliveryTestDataFactory.defaultCardDelivery(recipient);
            when(context.getBean(AddressProcessedImpl.class).processOriginalAndDestinationAddresses(any(), any()))
                    .thenReturn(DeliveryTestDataFactory.defaultAddressPair());
            when(context.getBean(RecipientProcessedImpl.class).processDelivery(event)).thenReturn(recipient);
            when(context.getBean(DeliveryMapper.class).toEntity(any(), any(), any(), any())).thenReturn(delivery);
            when(context.getBean(DeliveryMapper.class).toResponse(delivery)).thenReturn(
                    com.github.seecret1.delivery_service.dto.DeliveryResponse.builder()
                            .status(DeliveryStatus.NOT_COURIER)
                            .build()
            );
            when(context.getBean(CourierRepository.class).findFirstByBusyFalseAndDeletedFalseOrderByLastAssignedAtAsc())
                    .thenReturn(Optional.empty());
            when(context.getBean(DeliveryRepository.class).save(any())).thenAnswer(invocation -> {
                CardDelivery saved = invocation.getArgument(0);
                jdbc.update("insert into saved_delivery (status) values (?)", saved.getStatus().name());
                return saved;
            });

            var result = context.getBean(DeliveryService.class).create(event);
            assertThat(result.getStatus()).isEqualTo(DeliveryStatus.NOT_COURIER);

            assertThat(delivery.getCourier()).isNull();
            assertThat(jdbc.queryForObject("select status from saved_delivery", String.class))
                    .isEqualTo(DeliveryStatus.NOT_COURIER.name());
        }
    }

    @Test
    void propagatesCourierLookupFailureInsteadOfSavingDelivery() {
        try (var context = new AnnotationConfigApplicationContext(Config.class)) {
            var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
            var recipient = DeliveryTestDataFactory.defaultRecipient();
            when(context.getBean(AddressProcessedImpl.class).processOriginalAndDestinationAddresses(any(), any()))
                    .thenReturn(DeliveryTestDataFactory.defaultAddressPair());
            when(context.getBean(RecipientProcessedImpl.class).processDelivery(event)).thenReturn(recipient);
            when(context.getBean(DeliveryMapper.class).toEntity(any(), any(), any(), any()))
                    .thenReturn(DeliveryTestDataFactory.defaultCardDelivery(recipient));
            when(context.getBean(CourierRepository.class).findFirstByBusyFalseAndDeletedFalseOrderByLastAssignedAtAsc())
                    .thenThrow(new IllegalStateException("Database unavailable"));

            assertThatThrownBy(() -> context.getBean(DeliveryService.class).create(event))
                    .isInstanceOf(IllegalStateException.class).hasMessage("Database unavailable");
            verify(context.getBean(DeliveryRepository.class), never()).save(any());
        }
    }

    @Configuration
    @EnableTransactionManagement
    static class Config {
        @Bean(destroyMethod = "shutdown")
        DataSource dataSource() {
            return new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        }
        @Bean DataSourceTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
        @Bean JdbcTemplate jdbcTemplate(DataSource dataSource) { return new JdbcTemplate(dataSource); }
        @Bean CourierRepository courierRepository() { return mock(CourierRepository.class); }
        @Bean DeliveryRepository deliveryRepository() { return mock(DeliveryRepository.class); }
        @Bean DeliveryMapper deliveryMapper() { return mock(DeliveryMapper.class); }
        @Bean DeliveryNotificationService deliveryNotificationService() {
            return mock(DeliveryNotificationService.class);
        }
        @Bean
        AddressProcessedImpl addressProcessed() { return mock(AddressProcessedImpl.class); }
        @Bean
        RecipientProcessedImpl recipientProcessed() { return mock(RecipientProcessedImpl.class); }
        @Bean CourierService courierService(CourierRepository repository) {
            return new CourierServiceImpl(
                    repository,
                    mock(CourierMapper.class),
                    mock(UserServiceClient.class)
            );
        }
        @Bean DeliveryService deliveryService(
                RecipientProcessedImpl recipient,
                DeliveryRepository repository,
                DeliveryMapper mapper,
                AddressProcessedImpl addresses,
                CourierService courier,
                DeliveryNotificationService notifications
        ) {
            return new DeliveryServiceImpl(recipient, repository, mapper, addresses, courier, notifications);
        }
    }
}
