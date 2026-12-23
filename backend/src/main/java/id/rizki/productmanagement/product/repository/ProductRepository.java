package id.rizki.productmanagement.product.repository;

import id.rizki.productmanagement.product.entity.Product;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Integer> {

    // LOCATE searches for literal text, so % and _ are not treated as wildcards.
    @Query("""
            select p from Product p
            where (:name = '' or locate(:name, lower(p.name)) > 0)
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
            order by p.id desc
            """)
    List<Product> search(@Param("name") String name, @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice);
}
