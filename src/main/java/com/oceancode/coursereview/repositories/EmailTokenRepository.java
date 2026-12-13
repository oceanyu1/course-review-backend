package com.oceancode.coursereview.repositories;

import com.oceancode.coursereview.domain.entities.EmailToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailTokenRepository extends JpaRepository<EmailToken, UUID> {
    Optional<EmailToken> findByTokenHashAndType(String tokenHash, EmailToken.Type type);

    // Bulk deletes run straight away, unlike derived ones, and report how many rows they removed
    @Modifying
    @Query("DELETE FROM EmailToken t WHERE t.id = :id")
    int deleteTokenById(UUID id);

    @Modifying
    @Query("DELETE FROM EmailToken t WHERE t.userId = :userId AND t.type = :type")
    void deleteByUserIdAndType(UUID userId, EmailToken.Type type);

    @Modifying
    @Query("DELETE FROM EmailToken t WHERE t.userId = :userId")
    void deleteByUserId(UUID userId);

    @Modifying
    @Query("DELETE FROM EmailToken t WHERE t.expiresAt < :cutoff")
    void deleteExpiredBefore(Instant cutoff);
}
