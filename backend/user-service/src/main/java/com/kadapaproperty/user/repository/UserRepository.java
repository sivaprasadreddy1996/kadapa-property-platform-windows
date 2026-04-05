package com.kadapaproperty.user.repository;

import com.kadapaproperty.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByMobile(String mobile);
    boolean existsByMobile(String mobile);
}
