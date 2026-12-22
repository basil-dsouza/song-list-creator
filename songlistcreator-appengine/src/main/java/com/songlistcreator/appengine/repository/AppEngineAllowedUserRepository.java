package com.songlistcreator.appengine.repository;

import com.songlistcreator.appengine.domain.AllowedUserRecord;
import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.user.AllowedUser;
import com.songlistcreator.core.domain.user.AllowedUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@RequiredArgsConstructor
@Profile("!local")
public class AppEngineAllowedUserRepository implements AllowedUserRepository {

    private static final long CACHE_TTL_NANOS = 60_000_000_000L;

    private final DatastoreAllowedUserRepository datastoreRepository;

    private volatile Map<String, AllowedUser> cache = Map.of();
    private volatile long cacheExpiresAtNanos = 0L;
    private volatile boolean cacheValid = false;

    @Override
    public AllowedUser save(AllowedUser allowedUser) {
        AllowedUser saved = datastoreRepository.save(AllowedUserRecord.fromDomain(allowedUser)).toDomain();
        invalidateCache();
        return saved;
    }

    @Override
    public Optional<AllowedUser> findByEmail(String email) {
        String normalized = EmailNormalizer.normalize(email);
        if (normalized == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(getCache().get(normalized));
    }

    @Override
    public List<AllowedUser> findAll() {
        return new ArrayList<>(getCache().values());
    }

    @Override
    public void deleteByEmail(String email) {
        String normalized = EmailNormalizer.normalize(email);
        if (normalized != null) {
            datastoreRepository.deleteById(normalized);
            invalidateCache();
        }
    }

    private Map<String, AllowedUser> getCache() {
        long now = System.nanoTime();
        if (cacheValid && (now - cacheExpiresAtNanos) < 0) {
            return cache;
        }
        synchronized (this) {
            now = System.nanoTime();
            if (cacheValid && (now - cacheExpiresAtNanos) < 0) {
                return cache;
            }
            Map<String, AllowedUser> loaded = new ConcurrentHashMap<>();
            datastoreRepository.findAll().forEach(record -> {
                AllowedUser domain = record.toDomain();
                String key = EmailNormalizer.normalize(domain.getEmail());
                if (key != null) {
                    domain.setEmail(key);
                    loaded.put(key, domain);
                }
            });
            cache = loaded;
            cacheExpiresAtNanos = now + CACHE_TTL_NANOS;
            cacheValid = true;
            return cache;
        }
    }

    private void invalidateCache() {
        cacheValid = false;
    }
}
