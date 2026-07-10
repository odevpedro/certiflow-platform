package com.certiflow.domain.exception;

public class QuotaExceededException extends DomainException {

    private final String metric;
    private final long currentValue;
    private final long limitValue;

    public QuotaExceededException(String metric, long currentValue, long limitValue) {
        super("Quota exceeded for metric '" + metric + "': " + currentValue + "/" + limitValue);
        this.metric = metric;
        this.currentValue = currentValue;
        this.limitValue = limitValue;
    }

    public String getMetric() {
        return metric;
    }

    public long getCurrentValue() {
        return currentValue;
    }

    public long getLimitValue() {
        return limitValue;
    }
}
