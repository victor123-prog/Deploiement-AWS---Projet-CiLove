package com.cilove;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
public interface MessageRepo extends JpaRepository<Message,Long> {
  @Query("select m from Message m where (m.fromId=:a and m.toId=:b) or (m.fromId=:b and m.toId=:a) order by m.sentAt desc")
  List<Message> conversation(@Param("a") Long a, @Param("b") Long b, Pageable p);
  @Modifying @Transactional @Query("update Message m set m.readAt=:now where m.fromId=:peer and m.toId=:me and m.readAt is null")
  void markRead(@Param("peer") Long peer, @Param("me") Long me, @Param("now") Instant now);
  @Query("select m.fromId, count(m) from Message m where m.toId=:me and m.readAt is null group by m.fromId")
  List<Object[]> unread(@Param("me") Long me);
  List<Message> findByFromIdOrToId(Long a, Long b);
  @Transactional void deleteByFromIdOrToId(Long a, Long b);
}
