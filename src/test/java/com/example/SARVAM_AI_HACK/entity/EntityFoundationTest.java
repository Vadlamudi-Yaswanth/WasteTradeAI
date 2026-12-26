package com.example.SARVAM_AI_HACK.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityFoundationTest {

    @Test
    void businessOnCreatePopulatesIdAndTimestamps() {
        Business business = new Business();
        business.setName("EcoSteel Pvt Ltd");
        business.setAddress("Plot 12, Industrial Estate");
        business.setCity("Pune");
        business.setState("Maharashtra");
        business.setPostalCode("411001");

        business.onCreate();

        assertNotNull(business.getId());
        assertNotNull(business.getCreatedAt());
        assertNotNull(business.getUpdatedAt());
    }

    @Test
    void userOnCreateNormalizesEmailAndSetsDefaults() {
        User user = new User();
        user.setEmail("  Alice.Buyer@Example.COM  ");
        user.setName("Alice");
        user.setCredentialHash("hash");
        user.setRole(null);
        user.setStatus(null);

        user.onCreate();

        assertNotNull(user.getId());
        assertEquals("alice.buyer@example.com", user.getEmail());
        assertEquals(UserRole.USER, user.getRole());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());
    }

    @Test
    void listingOnCreateDefaultsToDraftAndPreservesBigDecimal() {
        WasteListing listing = new WasteListing();
        listing.setCategory(MaterialCategory.METAL);
        listing.setMaterial("Aluminium Scrap");
        listing.setUnit(MaterialUnit.KG);
        listing.setRemainingQuantity(new BigDecimal("1250.500"));
        listing.setPricePerUnit(new BigDecimal("185.75"));
        listing.setQuality(QualityGrade.A);
        listing.setStatus(null);

        listing.onCreate();

        assertNotNull(listing.getId());
        assertEquals(ListingStatus.DRAFT, listing.getStatus());
        assertEquals(new BigDecimal("1250.500"), listing.getRemainingQuantity());
        assertEquals(new BigDecimal("185.75"), listing.getPricePerUnit());
    }

    @Test
    void requirementAndOfferAndDealOnCreatePopulateDefaults() {
        BuyerRequirement req = new BuyerRequirement();
        req.setStatus(null);
        req.onCreate();
        assertNotNull(req.getId());
        assertEquals(RequirementStatus.DRAFT, req.getStatus());

        Offer offer = new Offer();
        offer.setStatus(null);
        offer.onCreate();
        assertNotNull(offer.getId());
        assertEquals(OfferStatus.PENDING, offer.getStatus());
        assertNotNull(offer.getCreatedAt());

        Deal deal = new Deal();
        deal.setStatus(null);
        deal.onCreate();
        assertNotNull(deal.getId());
        assertEquals(DealStatus.CONFIRMED, deal.getStatus());
        Instant created = deal.getCreatedAt();
        assertNotNull(created);
        deal.onUpdate();
        assertFalse(deal.getUpdatedAt().isBefore(created));
    }

    @Test
    void qualityGradeComparisonMatchesSpecification() {
        assertTrue(QualityGrade.A.meetsMinimum(QualityGrade.A));
        assertTrue(QualityGrade.A.meetsMinimum(QualityGrade.B));
        assertTrue(QualityGrade.A.meetsMinimum(QualityGrade.C));
        assertTrue(QualityGrade.B.meetsMinimum(QualityGrade.B));
        assertTrue(QualityGrade.B.meetsMinimum(QualityGrade.C));
        assertFalse(QualityGrade.B.meetsMinimum(QualityGrade.A));
        assertTrue(QualityGrade.C.meetsMinimum(QualityGrade.C));
        assertFalse(QualityGrade.C.meetsMinimum(QualityGrade.B));
    }

    @Test
    void domainEnumsMatchSchemaValues() {
        assertEquals(Set.of("USER", "ADMIN"), names(UserRole.values()));
        assertEquals(Set.of("ACTIVE", "DISABLED"), names(UserStatus.values()));
        assertEquals(Set.of("METAL", "PLASTIC", "TEXTILE", "PAPER"), names(MaterialCategory.values()));
        assertEquals(Set.of("KG", "TONNE", "PIECE"), names(MaterialUnit.values()));
        assertEquals(Set.of("A", "B", "C"), names(QualityGrade.values()));
        assertEquals(Set.of("DRAFT", "ACTIVE", "PAUSED", "CLOSED", "REMOVED"), names(ListingStatus.values()));
        assertEquals(Set.of("DRAFT", "ACTIVE", "CLOSED"), names(RequirementStatus.values()));
        assertEquals(Set.of("PENDING", "SUPERSEDED", "ACCEPTED", "REJECTED", "WITHDRAWN"), names(OfferStatus.values()));
        assertEquals(Set.of("CONFIRMED", "COMPLETED", "CANCELLED"), names(DealStatus.values()));
    }

    private <E extends Enum<E>> Set<String> names(E[] values) {
        return Stream.of(values).map(Enum::name).collect(Collectors.toSet());
    }
}
