package com.cilove;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
public interface BlockRepo extends JpaRepository<Block,Long> {
  boolean existsByBlockerIdAndBlockedId(Long a, Long b);
  List<Block> findByBlockerId(Long a);
  @Transactional void deleteByBlockerIdAndBlockedId(Long a, Long b);
  @Transactional void deleteByBlockerIdOrBlockedId(Long a, Long b);
}
