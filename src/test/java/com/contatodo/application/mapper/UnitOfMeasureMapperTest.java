package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreateUnitOfMeasureRequest;
import com.contatodo.application.dto.request.UpdateUnitOfMeasureRequest;
import com.contatodo.application.dto.response.UnitOfMeasureResponse;
import com.contatodo.domain.entities.UnitOfMeasure;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link UnitOfMeasureMapper}.
 */
class UnitOfMeasureMapperTest {

    private final UnitOfMeasureMapper mapper = new UnitOfMeasureMapper();

    @Test
    void toEntityMapsTheCreateRequestAndActivatesTheUnit() {
        CreateUnitOfMeasureRequest request = new CreateUnitOfMeasureRequest();
        request.setName("Kilogram");
        request.setAbrev("kg");
        request.setIsDivisible(true);

        UnitOfMeasure unitOfMeasure = mapper.toEntity(request, "company-1");

        assertNull(unitOfMeasure.getId());
        assertEquals("Kilogram", unitOfMeasure.getName());
        assertEquals("kg", unitOfMeasure.getAbrev());
        assertEquals("company-1", unitOfMeasure.getCompanyOid());
        assertTrue(unitOfMeasure.getIsActive());
        assertFalse(unitOfMeasure.getIsDeleted());
        assertTrue(unitOfMeasure.getIsDivisible());
    }

    @Test
    void toEntityDefaultsTheDivisibleFlagToFalseWhenTheRequestOmitsIt() {
        CreateUnitOfMeasureRequest request = new CreateUnitOfMeasureRequest();
        request.setName("Kilogram");
        request.setAbrev("kg");

        UnitOfMeasure unitOfMeasure = mapper.toEntity(request, "company-1");

        assertFalse(unitOfMeasure.getIsDivisible());
    }

    @Test
    void toEntityMapsThePackFlag() {
        CreateUnitOfMeasureRequest request = new CreateUnitOfMeasureRequest();
        request.setName("Docena");
        request.setAbrev("doc");
        request.setIsPack(true);

        UnitOfMeasure unitOfMeasure = mapper.toEntity(request, "company-1");

        assertTrue(unitOfMeasure.getIsPack());
        assertTrue(unitOfMeasure.isPack());
    }

    @Test
    void toEntityMapsTheDefaultFlag() {
        CreateUnitOfMeasureRequest request = new CreateUnitOfMeasureRequest();
        request.setName("Kilogram");
        request.setAbrev("kg");
        request.setIsDefault(true);

        UnitOfMeasure unitOfMeasure = mapper.toEntity(request, "company-1");

        assertTrue(unitOfMeasure.getIsDefault());
    }

    @Test
    void toEntityDefaultsTheDefaultFlagToFalseWhenTheRequestOmitsIt() {
        CreateUnitOfMeasureRequest request = new CreateUnitOfMeasureRequest();
        request.setName("Kilogram");
        request.setAbrev("kg");

        UnitOfMeasure unitOfMeasure = mapper.toEntity(request, "company-1");

        assertFalse(unitOfMeasure.getIsDefault());
    }

    @Test
    void toEntityDefaultsThePackFlagToFalseWhenTheRequestOmitsIt() {
        CreateUnitOfMeasureRequest request = new CreateUnitOfMeasureRequest();
        request.setName("Kilogram");
        request.setAbrev("kg");

        UnitOfMeasure unitOfMeasure = mapper.toEntity(request, "company-1");

        assertFalse(unitOfMeasure.getIsPack());
    }

    @Test
    void toResponseCopiesEveryField() {
        UnitOfMeasure unitOfMeasure = UnitOfMeasure.builder()
                .id("u-1")
                .name("Kilogram")
                .abrev("kg")
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .isDivisible(true)
                .isPack(true)
                .isDefault(true)
                .build();

        UnitOfMeasureResponse response = mapper.toResponse(unitOfMeasure);

        assertEquals("u-1", response.getId());
        assertEquals("Kilogram", response.getName());
        assertEquals("kg", response.getAbrev());
        assertEquals("company-1", response.getCompanyOid());
        assertTrue(response.getIsActive());
        assertFalse(response.getIsDeleted());
        assertTrue(response.getIsDivisible());
        assertTrue(response.getIsPack());
        assertTrue(response.getIsDefault());
    }

    @Test
    void updateEntityFromRequestOverridesTheEditableFieldsAndPreservesTheRest() {
        UnitOfMeasure existing = UnitOfMeasure.builder()
                .id("u-1")
                .name("Kilogram")
                .abrev("kg")
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .isDivisible(true)
                .isPack(true)
                .build();
        UpdateUnitOfMeasureRequest request = new UpdateUnitOfMeasureRequest();
        request.setName("Gram");
        request.setAbrev("g");
        request.setIsActive(false);
        request.setIsDeleted(true);
        request.setIsDivisible(false);
        request.setIsPack(false);

        UnitOfMeasure updated = mapper.updateEntityFromRequest(existing, request);

        assertEquals("u-1", updated.getId());
        assertEquals("Gram", updated.getName());
        assertEquals("g", updated.getAbrev());
        assertEquals("company-1", updated.getCompanyOid());
        assertFalse(updated.getIsActive());
        assertTrue(updated.getIsDeleted());
        assertFalse(updated.getIsDivisible());
        assertFalse(updated.getIsPack());
        assertFalse(updated.getIsDefault());
    }

    @Test
    void updateEntityFromRequestOverridesTheDefaultFlag() {
        UnitOfMeasure existing = UnitOfMeasure.builder()
                .id("u-1")
                .name("Kilogram")
                .abrev("kg")
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .isDefault(false)
                .build();
        UpdateUnitOfMeasureRequest request = new UpdateUnitOfMeasureRequest();
        request.setIsDefault(true);

        UnitOfMeasure updated = mapper.updateEntityFromRequest(existing, request);

        assertTrue(updated.getIsDefault());
    }

    @Test
    void updateEntityFromRequestClearsTheDefaultFlagWhenTheUnitIsDeleted() {
        UnitOfMeasure existing = UnitOfMeasure.builder()
                .id("u-1")
                .name("Kilogram")
                .abrev("kg")
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .isDefault(true)
                .build();
        UpdateUnitOfMeasureRequest request = new UpdateUnitOfMeasureRequest();
        request.setIsDeleted(true);
        request.setIsDefault(true);

        UnitOfMeasure updated = mapper.updateEntityFromRequest(existing, request);

        assertTrue(updated.getIsDeleted());
        assertFalse(updated.getIsDefault());
    }

    @Test
    void updateEntityFromRequestKeepsTheExistingValuesWhenTheRequestFieldIsNull() {
        UnitOfMeasure existing = UnitOfMeasure.builder()
                .id("u-1")
                .name("Kilogram")
                .abrev("kg")
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .isDivisible(true)
                .isPack(true)
                .isDefault(true)
                .build();
        UpdateUnitOfMeasureRequest request = new UpdateUnitOfMeasureRequest();

        UnitOfMeasure updated = mapper.updateEntityFromRequest(existing, request);

        assertEquals("u-1", updated.getId());
        assertEquals("Kilogram", updated.getName());
        assertEquals("kg", updated.getAbrev());
        assertEquals("company-1", updated.getCompanyOid());
        assertTrue(updated.getIsActive());
        assertFalse(updated.getIsDeleted());
        assertTrue(updated.getIsDivisible());
        assertTrue(updated.getIsPack());
        assertTrue(updated.getIsDefault());
    }
}
