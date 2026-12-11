package az.naxish.assistant;

import az.naxish.common.domain.AbstractEntity;
import az.naxish.common.i18n.LocalizedText;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.Map;

@Entity
@Table(name = "faq_entries")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class FaqEntry extends AbstractEntity {

    @Column(nullable = false)
    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, List<String>> questions;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText answer;

    private String link;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean active;

    public String question(String language) {
        List<String> variants = questions.getOrDefault("en".equals(language) ? "en" : "az", List.of());
        return variants.isEmpty() ? null : variants.getFirst();
    }
}
