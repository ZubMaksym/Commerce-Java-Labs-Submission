package market.cosmocats.exchange;

public final class ExchangeUnavailableException extends RuntimeException {
    public ExchangeUnavailableException() {
        super("A lunar credit exchange rate is currently unavailable.");
    }
}
