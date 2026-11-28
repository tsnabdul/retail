package com.aone.repo;

import com.aone.model.Trip;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TripRepo extends JpaRepository<Trip, Long> {
    @Query("select t from Trip t where lower(t.origin) like lower(concat('%', :o, '%')) "
         + "and lower(t.destination) like lower(concat('%', :d, '%')) "
         + "and t.departAt >= :from and t.departAt < :to order by t.departAt")
    List<Trip> search(@Param("o") String origin, @Param("d") String destination,
                      @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
