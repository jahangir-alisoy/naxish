package az.naxish.inbox;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record InboxDto(long unread, List<Item> items) {

    public record Item(UUID id, String kind, Map<String, String> params, OfferRef offer, boolean read, Instant createdAt) {
    }

    public record OfferRef(String slug, String title, String imagePath) {
    }
}
