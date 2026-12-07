package com.opakowania.demo.repository;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface ProductPackagingRepository extends ReactiveCrudRepository<ProductPackagingEntity, Long> {
    Flux<ProductPackagingEntity> findByProductIdentifier(String productIdentifier);
}