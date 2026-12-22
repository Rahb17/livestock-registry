package com.livestock.registry.repository;

import com.livestock.registry.entity.Animal;
import com.livestock.registry.enums.AnimalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

    boolean existsByFarmerIdAndStatus(Long farmerId, AnimalStatus status);

    boolean existsByTagNumber(String tagNumber);

    @Query("SELECT a FROM Animal a JOIN FETCH a.farmer WHERE a.id = :id")
    Optional<Animal> findByIdWithFarmer(@Param("id") Long id);
}
