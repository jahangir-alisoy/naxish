package az.naxish.common.error;

import lombok.Getter;

import java.time.Duration;

@Getter
public class RateLimitedException extends RuntimeException {

    private final ErrorCode code;
    private final transient Duration retryAfter;

    public RateLimitedException(ErrorCode code, Duration retryAfter) {
        super(code.name());
        this.code = code;
        this.retryAfter = retryAfter;
    }

    public Duration retryAfter() {
        return retryAfter;
    }
}
