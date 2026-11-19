package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.mapper.CardMapper;
import com.github.seecret1.cardservice.repository.CardRepository;
import com.github.seecret1.cardservice.service.impl.CardServiceImpl;
import com.github.seecret1.common.model.PageModel;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.annotation.AnnotationCacheOperationSource;
import org.springframework.cache.interceptor.CacheInterceptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class CardPaginationCacheTest {
    @Test
    void cachesEachUserPageAndSizeSeparately() {
        var repository = mock(CardRepository.class);
        when(repository.findAllByUserId(anyString(), any())).thenReturn(Page.empty());
        var target = new CardServiceImpl(
                null, null, repository, mock(CardMapper.class), null, null, null);
        var interceptor = new CacheInterceptor();
        interceptor.setCacheManager(new ConcurrentMapCacheManager());
        interceptor.setCacheOperationSources(new AnnotationCacheOperationSource());
        interceptor.afterPropertiesSet();
        interceptor.afterSingletonsInstantiated();
        var factory = new ProxyFactory(target);
        factory.addAdvice(interceptor);
        var service = (CardService) factory.getProxy();
        service.findYourCards("user", new PageModel(0, 20));
        service.findYourCards("user", new PageModel(1, 20));
        service.findYourCards("user", new PageModel(0, 10));
        service.findYourCards("other", new PageModel(0, 20));
        service.findYourCards("user", new PageModel(0, 20));
        verify(repository, times(1)).findAllByUserId("user", PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        verify(repository).findAllByUserId("user", PageRequest.of(1, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        verify(repository).findAllByUserId("user", PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        verify(repository).findAllByUserId("other", PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        verifyNoMoreInteractions(repository);
    }
}
