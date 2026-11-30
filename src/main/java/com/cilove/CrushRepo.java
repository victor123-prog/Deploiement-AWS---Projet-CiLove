package com.cilove;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
public interface CrushRepo extends JpaRepository<Crush,Long> {
  boolean existsByFromIdAndToId(Long from, Long to);
  List<Crush> findByFromId(Long from);
  Optional<Crush> findByFromIdAndToId(Long from, Long to);
  @Transactional void deleteByFromIdOrToId(Long a, Long b);
}
