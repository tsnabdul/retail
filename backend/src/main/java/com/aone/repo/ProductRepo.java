package com.aone.repo;

import com.aone.model.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepo extends JpaRepository<Product, Long> {
    List<Product> findByVendorIdAndAvailableTrue(Long vendorId);
}
