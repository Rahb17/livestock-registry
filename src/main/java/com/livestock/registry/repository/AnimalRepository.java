package com.livestock.registry.repository;

import com.livestock.registry.entity.Animal;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.Species;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

    boolean existsByFarmerIdAndStatus(Long farmerId, AnimalStatus status);

    boolean existsByTagNumber(String tagNumber);

    @Query("SELECT a FROM Animal a JOIN FETCH a.farmer WHERE a.id = :id")
    Optional<Animal> findByIdWithFarmer(@Param("id") Long id);

    @Query(
            value = """
                    SELECT a FROM Animal a JOIN FETCH a.farmer
                    WHERE (:species IS NULL OR a.species = :species)
                      AND (:status IS NULL OR a.status = :status)
                      AND (:farmerId IS NULL OR a.farmer.id = :farmerId)
                    """,
            countQuery = """
                    SELECT COUNT(a) FROM Animal a
                    WHERE (:species IS NULL OR a.species = :species)
                      AND (:status IS NULL OR a.status = :status)
                      AND (:farmerId IS NULL OR a.farmer.id = :farmerId)
                    """
    )
    Page<Animal> findByFilters(
            @Param("species") Species species,
            @Param("status") AnimalStatus status,
            @Param("farmerId") Long farmerId,
            Pageable pageable
    );
}
