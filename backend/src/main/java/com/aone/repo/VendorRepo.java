package com.aone.repo;

import com.aone.model.Vendor;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VendorRepo extends JpaRepository<Vendor, Long> {
    @Query("select v from Vendor v where lower(v.name) like lower(concat('%', :q, '%')) "
         + "and (:type = '' or v.type = :type) order by v.rating desc")
    List<Vendor> search(@Param("q") String q, @Param("type") String type);
}
