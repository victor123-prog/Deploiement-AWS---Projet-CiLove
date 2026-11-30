package com.cilove;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
public interface UserRepo extends JpaRepository<AppUser,Long> {
  Optional<AppUser> findByEmail(String email);
  @Query("select u from AppUser u where u.suspended=false and u.id in (select c.toId from Crush c where c.fromId=:me) and u.id in (select c.fromId from Crush c where c.toId=:me) and u.id not in (select b.blockedId from Block b where b.blockerId=:me) and u.id not in (select b.blockerId from Block b where b.blockedId=:me)")
  List<AppUser> matches(@Param("me") Long me);
  /** Personnes qui m'ont liké, sans réponse de ma part (ni like en retour, ni refus), hors blocages et comptes inactifs. */
  @Query("select u from AppUser u where u.suspended=false and u.emailVerified=true and u.id in (select c.fromId from Crush c where c.toId=:me and (c.declined is null or c.declined=false)) and u.id not in (select x.toId from Crush x where x.fromId=:me) and u.id not in (select b.blockedId from Block b where b.blockerId=:me) and u.id not in (select b.blockerId from Block b where b.blockedId=:me) order by u.id desc")
  List<AppUser> likedMe(@Param("me") Long me);
}
