package com.opakowania.demo.repository;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface PackagingComponentRepository extends ReactiveCrudRepository<PackagingComponentEntity, Long> {
    Flux<PackagingComponentEntity> findByMaterialType(String materialType);
}