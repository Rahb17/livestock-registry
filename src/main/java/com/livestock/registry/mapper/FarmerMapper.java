package com.livestock.registry.mapper;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.FarmerStatus;
import org.springframework.stereotype.Component;

@Component
public class FarmerMapper {

    public Farmer toEntity(CreateFarmerRequest request) {
        Farmer farmer = new Farmer();
        farmer.setName(request.getName().trim());
        farmer.setMobile(request.getMobile());
        farmer.setVillage(request.getVillage().trim());
        farmer.setStatus(FarmerStatus.ACTIVE);
        return farmer;
    }

    public FarmerResponse toResponse(Farmer farmer) {
        return new FarmerResponse(
                farmer.getId(),
                farmer.getName(),
                farmer.getMobile(),
                farmer.getVillage(),
                farmer.getStatus(),
                farmer.getCreatedAt()
        );
    }
}
