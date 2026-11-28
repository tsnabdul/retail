package com.aone.web;

import com.aone.model.Product;
import com.aone.model.Trip;
import com.aone.model.Vendor;
import com.aone.repo.ProductRepo;
import com.aone.repo.TripRepo;
import com.aone.repo.VendorRepo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Public browsing endpoints (no login needed). */
@RestController
@RequestMapping("/api")
public class CatalogController {
    private final VendorRepo vendors;
    private final ProductRepo products;
    private final TripRepo trips;

    public CatalogController(VendorRepo vendors, ProductRepo products, TripRepo trips) {
        this.vendors = vendors;
        this.products = products;
        this.trips = trips;
    }

    @GetMapping("/vendors")
    public List<Vendor> vendors(@RequestParam(defaultValue = "") String q,
                                @RequestParam(defaultValue = "") String type) {
        return vendors.search(q.trim(), type.trim().toUpperCase());
    }

    @GetMapping("/vendors/{id}/products")
    public List<Product> menu(@PathVariable Long id) {
        if (!vendors.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vendor not found");
        return products.findByVendorIdAndAvailableTrue(id);
    }

    @GetMapping("/trips")
    public List<Trip> trips(@RequestParam(defaultValue = "") String origin,
                            @RequestParam(defaultValue = "") String destination,
                            @RequestParam(required = false) String date) {
        LocalDateTime from;
        LocalDateTime to;
        if (date == null || date.isBlank()) {
            from = LocalDateTime.now();
            to = from.plusDays(365);
        } else {
            try {
                LocalDate d = LocalDate.parse(date);
                from = d.atStartOfDay();
                to = d.plusDays(1).atStartOfDay();
            } catch (Exception e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "date must be yyyy-MM-dd");
            }
        }
        return trips.search(origin.trim(), destination.trim(), from, to);
    }
}
