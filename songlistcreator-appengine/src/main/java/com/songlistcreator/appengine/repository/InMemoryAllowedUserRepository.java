package com.songlistcreator.appengine.repository;

import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.user.AllowedUser;
import com.songlistcreator.core.domain.user.AllowedUserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@Profile("local")
public class InMemoryAllowedUserRepository implements AllowedUserRepository {

    private final Map<String, AllowedUser> store = new ConcurrentHashMap<>();

    @Override
    public AllowedUser save(AllowedUser allowedUser) {
        String key = EmailNormalizer.normalize(allowedUser.getEmail());
        AllowedUser copy = AllowedUser.builder()
                .email(key)
                .note(allowedUser.getNote())
                .addedBy(allowedUser.getAddedBy())
                .addedAt(allowedUser.getAddedAt())
                .build();
        store.put(key, copy);
        return copy;
    }

    @Override
    public Optional<AllowedUser> findByEmail(String email) {
        String key = EmailNormalizer.normalize(email);
        return key == null ? Optional.empty() : Optional.ofNullable(store.get(key));
    }

    @Override
    public List<AllowedUser> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void deleteByEmail(String email) {
        String key = EmailNormalizer.normalize(email);
        if (key != null) {
            store.remove(key);
        }
    }
}
