package com.cilove;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
public interface PhotoRepo extends JpaRepository<Photo,Long> {
  List<Photo> findByUserIdOrderByIdAsc(Long userId);
  List<Photo> findByUserIdInOrderByIdAsc(Collection<Long> ids);
  long countByUserId(Long userId);
  @Transactional void deleteByUserId(Long userId);
}
