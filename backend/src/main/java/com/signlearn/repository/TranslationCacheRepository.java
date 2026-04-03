package com.signlearn.repository;

import com.signlearn.entity.TranslationCache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TranslationCacheRepository extends JpaRepository<TranslationCache, String> {
    Optional<TranslationCache> findByCacheKey(String cacheKey);
}

