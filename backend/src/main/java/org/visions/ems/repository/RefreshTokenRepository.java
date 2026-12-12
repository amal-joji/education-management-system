package org.visions.ems.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.RefreshToken;

import java.util.Optional;

public interface RefreshTokenRepository extends MongoRepository<RefreshToken, String> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void deleteByUserId(String userId);
}
