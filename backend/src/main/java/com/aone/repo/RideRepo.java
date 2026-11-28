package com.aone.repo;

import com.aone.model.Ride;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideRepo extends JpaRepository<Ride, Long> {
    List<Ride> findByUserIdOrderByIdDesc(Long userId);
}
