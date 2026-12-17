package com.contatodo.adapters.outbound.persistence;

import com.contatodo.domain.entities.Product;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.SaleRepository;
import com.contatodo.domain.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DuplicateKeyException;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests verifying that repository adapters round-trip immutable
 * domain entities through real MongoDB.
 *
 * <p>The container starts automatically when Docker is available and the
 * tests are skipped gracefully otherwise.</p>
 */
@SpringBootTest(properties = "JWT_SECRET=integration-test-secret-0123456789abcdef0123456789abcdef")
@Testcontainers(disabledWithoutDocker = true)
class MongoPersistenceRoundTripTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Test
    void userRoundTripPreservesImmutableEntity() {
        User user = User.builder()
                .userName("roundtrip")
                .email("roundtrip@example.com")
                .password("hashed")
                .name("Round Trip")
                .phoneNumber("987654321")
                .branchOid("branch-roundtrip")
                .build();

        User saved = userRepository.save(user);
        Optional<User> reloaded = userRepository.findByEmail("roundtrip@example.com");

        assertTrue(reloaded.isPresent());
        assertEquals(saved.getId(), reloaded.get().getId());
        assertEquals("roundtrip", reloaded.get().getUserName());
        assertEquals("hashed", reloaded.get().getPassword());
        assertEquals("987654321", reloaded.get().getPhoneNumber());
        assertEquals("branch-roundtrip", reloaded.get().getBranchOid());
    }

    @Test
    void productRoundTripResolvesByCode() {
        Product product = Product.builder()
                .name("Cafe Roundtrip")
                .packSize(12)
                .stock(7)
                .code("9998")
                .barcode("7501234567890")
                .realCost(70.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-roundtrip")
                .companyOid(CompanyOid.of("company-roundtrip"))
                .createdDate(java.time.LocalDateTime.now())
                .updatedDate(java.time.LocalDateTime.now())
                .build();

        Product saved = productRepository.save(product);
        Optional<Product> reloaded = productRepository.findByCode(CompanyOid.of("company-roundtrip"), "9998");

        assertTrue(reloaded.isPresent());
        assertEquals(saved.getId(), reloaded.get().getId());
        assertEquals(7, reloaded.get().getStock());
        assertEquals(12, reloaded.get().getPackSize());
        assertEquals("7501234567890", reloaded.get().getBarcode());
        assertEquals(Double.valueOf(10.0), reloaded.get().getUnitRealCost());

        Optional<Product> byBarcode = productRepository.findByBarcode(
                CompanyOid.of("company-roundtrip"),
                "7501234567890"
        );
        assertTrue(byBarcode.isPresent());
        assertEquals(saved.getId(), byBarcode.get().getId());

        Optional<Product> otherCompany = productRepository.findByBarcode(
                CompanyOid.of("other-company"),
                "7501234567890"
        );
        assertTrue(otherCompany.isEmpty());
    }

    @Test
    void dailySaleNumbersAreConsecutivePerCompanyAndDate() {
        CompanyOid companyOid = CompanyOid.of("company-counter");
        LocalDate date = LocalDate.of(2026, 10, 15);

        assertEquals(1L, saleRepository.nextDailySaleNumber(companyOid, date));
        assertEquals(2L, saleRepository.nextDailySaleNumber(companyOid, date));
        assertEquals(1L, saleRepository.nextDailySaleNumber(CompanyOid.of("other-counter"), date));
        assertEquals(1L, saleRepository.nextDailySaleNumber(companyOid, date.plusDays(1)));
    }

    @Test
    void productBarcodeMustBeUniqueInsideTheCompany() {
        productRepository.save(roundTripProduct("Unique One", "7001", "7509999999999", "company-unique"));

        Product duplicate = roundTripProduct("Unique Two", "7002", "7509999999999", "company-unique");

        assertThrows(DuplicateKeyException.class, () -> productRepository.save(duplicate));
    }

    @Test
    void productsWithoutBarcodeCanCoexistInsideTheCompany() {
        productRepository.save(roundTripProduct("No Barcode One", "7101", null, "company-no-barcode"));
        Product second = roundTripProduct("No Barcode Two", "7102", null, "company-no-barcode");

        assertDoesNotThrow(() -> productRepository.save(second));
    }

    private Product roundTripProduct(String name, String code, String barcode, String companyOid) {
        return Product.builder()
                .name(name)
                .stock(1)
                .code(code)
                .barcode(barcode)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-roundtrip")
                .companyOid(CompanyOid.of(companyOid))
                .createdDate(java.time.LocalDateTime.now())
                .updatedDate(java.time.LocalDateTime.now())
                .build();
    }
}
