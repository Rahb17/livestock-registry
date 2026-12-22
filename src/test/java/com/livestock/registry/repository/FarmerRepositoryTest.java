package com.livestock.registry.repository;

import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.FarmerStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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

    @Test
    void existsByMobileAndIdNot_excludesCurrentFarmer() {
        Farmer f1 = persistFarmer("Rajan Nair", "9847111111", "Kottayam", FarmerStatus.ACTIVE);
        Farmer f2 = persistFarmer("Meera Menon", "9847222222", "Thrissur", FarmerStatus.INACTIVE);
        entityManager.flush();

        assertFalse(farmerRepository.existsByMobileAndIdNot("9847111111", f1.getId()));
        assertTrue(farmerRepository.existsByMobileAndIdNot("9847222222", f1.getId()));
        assertFalse(farmerRepository.existsByMobileAndIdNot("9847999999", f1.getId()));
        assertTrue(farmerRepository.existsByMobileAndIdNot("9847111111", f2.getId()));
    }

    @Test
    void findAllAndFindByStatus_paginateAndSortByIdAscendingInDatabase() {
        Farmer f1 = persistFarmer("Rajan Nair", "9847111111", "Kottayam", FarmerStatus.ACTIVE);
        Farmer f2 = persistFarmer("Meera Menon", "9847222222", "Thrissur", FarmerStatus.INACTIVE);
        Farmer f3 = persistFarmer("Arjun Pillai", "9847333333", "Alappuzha", FarmerStatus.ACTIVE);
        Farmer f4 = persistFarmer("Lakshmi Devi", "9847444444", "Palakkad", FarmerStatus.INACTIVE);
        Farmer f5 = persistFarmer("Vijay Kumar", "9847555555", "Kollam", FarmerStatus.ACTIVE);
        entityManager.flush();
        entityManager.clear();

        Pageable page0Size2 = PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "id"));
        Page<Farmer> allPage0 = farmerRepository.findAll(page0Size2);
        assertEquals(2, allPage0.getContent().size());
        assertEquals(5, allPage0.getTotalElements());
        assertEquals(3, allPage0.getTotalPages());
        assertEquals(f1.getId(), allPage0.getContent().get(0).getId());
        assertEquals(f2.getId(), allPage0.getContent().get(1).getId());

        Page<Farmer> activePage = farmerRepository.findByStatus(FarmerStatus.ACTIVE, page0Size2);
        assertEquals(2, activePage.getContent().size());
        assertEquals(3, activePage.getTotalElements());
        assertEquals(2, activePage.getTotalPages());
        assertEquals(f1.getId(), activePage.getContent().get(0).getId());
        assertEquals(f3.getId(), activePage.getContent().get(1).getId());

        Page<Farmer> inactivePage = farmerRepository.findByStatus(
                FarmerStatus.INACTIVE,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"))
        );
        assertEquals(2, inactivePage.getContent().size());
        assertEquals(2, inactivePage.getTotalElements());
        assertEquals(f2.getId(), inactivePage.getContent().get(0).getId());
        assertEquals(f4.getId(), inactivePage.getContent().get(1).getId());

        Page<Farmer> outOfRangePage = farmerRepository.findByStatus(
                FarmerStatus.ACTIVE,
                PageRequest.of(5, 2, Sort.by(Sort.Direction.ASC, "id"))
        );
        assertTrue(outOfRangePage.isEmpty());
        assertEquals(3, outOfRangePage.getTotalElements());
        assertEquals(f5.getId(), farmerRepository.findByStatus(
                FarmerStatus.ACTIVE,
                PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "id"))
        ).getContent().get(0).getId());
    }

    private Farmer persistFarmer(String name, String mobile, String village, FarmerStatus status) {
        Farmer farmer = new Farmer();
        farmer.setName(name);
        farmer.setMobile(mobile);
        farmer.setVillage(village);
        farmer.setStatus(status);
        return entityManager.persist(farmer);
    }
}
