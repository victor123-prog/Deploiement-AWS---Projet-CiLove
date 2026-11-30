package com.cilove;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
public interface TokenRepo extends JpaRepository<AuthToken,Long> {
  Optional<AuthToken> findByTokenHashAndType(String hash, String type);
  @Transactional void deleteByUserId(Long userId);
  @Transactional void deleteByUserIdAndType(Long userId, String type);
}
