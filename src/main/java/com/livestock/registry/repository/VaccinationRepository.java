package com.livestock.registry.repository;

import com.livestock.registry.entity.Vaccination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface VaccinationRepository extends JpaRepository<Vaccination, Long> {

    @Query("""
            SELECT COUNT(v) > 0 FROM Vaccination v
            WHERE v.animal.id = :animalId
              AND LOWER(TRIM(v.vaccineName)) = LOWER(:vaccineName)
              AND v.vaccinationDate BETWEEN :windowStart AND :windowEnd
            """)
    boolean existsDuplicateWithinWindow(
            @Param("animalId") Long animalId,
            @Param("vaccineName") String vaccineName,
            @Param("windowStart") LocalDate windowStart,
            @Param("windowEnd") LocalDate windowEnd
    );

    @Query("""
            SELECT v FROM Vaccination v
            JOIN FETCH v.animal
            WHERE v.animal.id = :animalId
            ORDER BY v.vaccinationDate DESC, v.id DESC
            """)
    List<Vaccination> findByAnimalIdWithAnimalOrdered(@Param("animalId") Long animalId);
}
