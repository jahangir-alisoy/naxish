package az.naxish.payment;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CheckoutMetadata {

    public static final String PURPOSE = "purpose";
    public static final String USER_ID = "userId";
    public static final String PAYMENT_ID = "paymentId";
    public static final String PROMO_CODE_ID = "promoCodeId";
    public static final String ORDER = "ORDER";
    public static final String PLUS = "PLUS";
    public static final String GIFT = "GIFT";
}
