package com.aone.repo;

import com.aone.model.TripBooking;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripBookingRepo extends JpaRepository<TripBooking, Long> {
    List<TripBooking> findByUserIdOrderByIdDesc(Long userId);
}
