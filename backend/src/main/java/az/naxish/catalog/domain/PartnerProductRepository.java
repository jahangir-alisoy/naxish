package az.naxish.catalog.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PartnerProductRepository extends JpaRepository<PartnerProduct, UUID> {
}
