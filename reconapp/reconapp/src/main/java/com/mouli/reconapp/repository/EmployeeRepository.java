package com.mouli.reconapp.repository;
import com.mouli.reconapp.entity.Empolyee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Empolyee, Long> {
    Empolyee findByEmployeeId(String employeeId);
    Optional<Empolyee> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query(value="select * from empolyee where email = :email",nativeQuery = true)
    public String loadUserByUsername(String email);
}
