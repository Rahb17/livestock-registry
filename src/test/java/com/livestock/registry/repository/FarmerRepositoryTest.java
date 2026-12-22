package com.livestock.registry.repository;

import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.FarmerStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class FarmerRepositoryTest {

    @Autowired
    private FarmerRepository farmerRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void saveFarmer_withVillageLongerThan255Chars_persistsWithoutTruncation() {
        String longVillage = "Kottayam-".repeat(60); // 540 characters

        Farmer farmer = new Farmer();
        farmer.setName("Rajan Nair");
        farmer.setMobile("9847123456");
        farmer.setVillage(longVillage);

        Farmer saved = farmerRepository.saveAndFlush(farmer);
        entityManager.clear();

        Farmer reloaded = farmerRepository.findById(saved.getId()).orElseThrow();
        assertNotNull(reloaded.getCreatedAt());
        assertEquals(FarmerStatus.ACTIVE, reloaded.getStatus());
        assertEquals(longVillage, reloaded.getVillage());
        assertEquals(540, reloaded.getVillage().length());
    }

    @Test
    void existsByMobile_returnsTrueOnlyWhenMobileExists() {
        Farmer farmer = new Farmer();
        farmer.setName("Meera Menon");
        farmer.setMobile("9895234567");
        farmer.setVillage("Thrissur");
        farmerRepository.saveAndFlush(farmer);

        assertTrue(farmerRepository.existsByMobile("9895234567"));
        assertFalse(farmerRepository.existsByMobile("9895000000"));
    }
}
