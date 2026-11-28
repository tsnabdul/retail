package com.aone;

import com.aone.model.Product;
import com.aone.model.Trip;
import com.aone.model.Vendor;
import com.aone.repo.ProductRepo;
import com.aone.repo.TripRepo;
import com.aone.repo.VendorRepo;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Loads demo vendors, menus and intercity trips into an empty database. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final VendorRepo vendors;
    private final ProductRepo products;
    private final TripRepo trips;

    public DataSeeder(VendorRepo vendors, ProductRepo products, TripRepo trips) {
        this.vendors = vendors;
        this.products = products;
        this.trips = trips;
    }

    @Override
    public void run(String... args) {
        if (vendors.count() == 0) {
            long a = vendor("Spice Garden", "FOOD", "12 Market Road", 4.6);
            item(a, "Chicken Biryani", "180"); item(a, "Paneer Butter Masala", "160");
            item(a, "Veg Fried Rice", "120"); item(a, "Parotta (2 pcs)", "40");
            long b = vendor("Tiffin Corner", "FOOD", "5 Temple Street", 4.4);
            item(b, "Idli (4 pcs)", "50"); item(b, "Masala Dosa", "70"); item(b, "Filter Coffee", "25");
            long c = vendor("Fresh Basket", "GROCERY", "9 Bazaar Lane", 4.5);
            item(c, "Rice 5 kg", "340"); item(c, "Toor Dal 1 kg", "150"); item(c, "Milk 1 L", "56");
            item(c, "Eggs (12)", "84");
            long d = vendor("City Pharmacy & Needs", "SHOP", "21 Main Road", 4.2);
            item(d, "Hand Wash 250 ml", "75"); item(d, "Notebook A4", "60"); item(d, "Phone Charger Cable", "199");
        }
        if (trips.count() == 0) {
            LocalDateTime base = LocalDateTime.now().with(LocalTime.of(6, 0)).plusDays(1);
            for (int day = 0; day < 7; day++) {
                trip("Chennai", "Madurai", base.plusDays(day).plusHours(0), "Southern Express", 30, "650");
                trip("Madurai", "Chennai", base.plusDays(day).plusHours(14), "Southern Express", 30, "650");
                trip("Tirunelveli", "Coimbatore", base.plusDays(day).plusHours(8), "Hill Line", 24, "540");
            }
        }
    }

    private long vendor(String name, String type, String addr, double rating) {
        Vendor v = new Vendor();
        v.name = name; v.type = type; v.address = addr; v.rating = rating; v.openNow = true;
        return vendors.save(v).id;
    }

    private void item(long vendorId, String name, String price) {
        Product p = new Product();
        p.vendorId = vendorId; p.name = name; p.price = new BigDecimal(price); p.available = true;
        products.save(p);
    }

    private void trip(String from, String to, LocalDateTime at, String op, int seats, String price) {
        Trip t = new Trip();
        t.origin = from; t.destination = to; t.departAt = at; t.operator = op;
        t.seatsAvailable = seats; t.pricePerSeat = new BigDecimal(price);
        trips.save(t);
    }
}
