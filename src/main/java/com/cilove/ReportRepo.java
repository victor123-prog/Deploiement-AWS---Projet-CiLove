package com.cilove;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
public interface ReportRepo extends JpaRepository<Report,Long> {
  List<Report> findByStatusOrderByCreatedAtAsc(String status);
  List<Report> findByReportedIdAndStatus(Long id, String status);
  long countByReportedIdAndStatus(Long id, String status);
  boolean existsByReporterIdAndReportedIdAndStatus(Long a, Long b, String status);
}
