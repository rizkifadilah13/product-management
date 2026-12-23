package id.rizki.productmanagement.auth.repository;

import id.rizki.productmanagement.auth.entity.AppUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Integer> {

    boolean existsByEmail(String email);

    Optional<AppUser> findByEmail(String email);
}
