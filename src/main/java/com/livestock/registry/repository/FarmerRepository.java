package com.livestock.registry.repository;

import com.livestock.registry.entity.Farmer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FarmerRepository extends JpaRepository<Farmer, Long> {

    boolean existsByMobile(String mobile);
}
