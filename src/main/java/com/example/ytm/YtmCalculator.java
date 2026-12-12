package com.example.ytm;

public final class YtmCalculator {

    private static final double TOLERANCE = 1e-12;
    private static final int MAX_ITERATIONS = 200;
    private static final double MAX_RATE = 1_000.0;

    private YtmCalculator() {
    }

    public record Params(
            double faceValue,
            double couponRate,
            int couponsPerYear,
            int yearsToMaturity,
            double purchasePrice,
            double taxRate) {

        public Params {
            if (faceValue <= 0) {
                throw new IllegalArgumentException("faceValue must be > 0");
            }
            if (couponRate < 0 || couponRate > 1) {
                throw new IllegalArgumentException("couponRate must be in [0, 1]");
            }
            if (couponsPerYear != 1 && couponsPerYear != 2 && couponsPerYear != 4 && couponsPerYear != 12) {
                throw new IllegalArgumentException("couponsPerYear must be 1, 2, 4 or 12");
            }
            if (yearsToMaturity < 1) {
                throw new IllegalArgumentException("yearsToMaturity must be >= 1");
            }
            if (purchasePrice <= 0) {
                throw new IllegalArgumentException("purchasePrice must be > 0");
            }
            if (taxRate < 0 || taxRate > 1) {
                throw new IllegalArgumentException("taxRate must be in [0, 1]");
            }
        }
    }

    public record Result(
            double nominalYtm,
            double effectiveYtm,
            double netCoupon,
            double netRedemption,
            int periods,
            int iterations,
            double futureValue,
            double totalReturn) {
    }

    public static Result calculate(Params p) {
        int periods = p.yearsToMaturity() * p.couponsPerYear();
        double netCoupon = p.faceValue() * p.couponRate() / p.couponsPerYear() * (1 - p.taxRate());
        double discount = Math.max(0, p.faceValue() - p.purchasePrice());
        double netRedemption = p.faceValue() - p.taxRate() * discount;

        double low = -p.couponsPerYear() * (1 - 1e-9);
        double high = 1.0;
        while (presentValue(p, netCoupon, netRedemption, periods, high) > p.purchasePrice()) {
            high *= 2;
            if (high > MAX_RATE) {
                throw new IllegalStateException("YTM is out of the supported range");
            }
        }

        double mid = low;
        int iterations = 0;
        while (iterations < MAX_ITERATIONS) {
            mid = (low + high) / 2;
            double pv = presentValue(p, netCoupon, netRedemption, periods, mid);
            if (Math.abs(pv - p.purchasePrice()) <= TOLERANCE) {
                break;
            }
            if (pv > p.purchasePrice()) {
                low = mid;
            } else {
                high = mid;
            }
            iterations++;
        }

        double nominalYtm = mid;
        double growth = 1 + nominalYtm / p.couponsPerYear();
        double effectiveYtm = Math.pow(growth, p.couponsPerYear()) - 1;
        double futureValue = futureValue(netCoupon, netRedemption, periods, growth);
        double totalReturn = futureValue / p.purchasePrice() - 1;

        return new Result(nominalYtm, effectiveYtm, netCoupon, netRedemption,
                periods, iterations, futureValue, totalReturn);
    }

    private static double presentValue(Params p, double netCoupon, double netRedemption,
                                       int periods, double rate) {
        double growth = 1 + rate / p.couponsPerYear();
        double discountFactor = Math.pow(growth, periods);
        double couponSum = 0;
        for (int k = 1; k <= periods; k++) {
            couponSum += netCoupon / Math.pow(growth, k);
        }
        return couponSum + netRedemption / discountFactor;
    }

    private static double futureValue(double netCoupon, double netRedemption,
                                      int periods, double growth) {
        double accumulated = 0;
        for (int k = 1; k <= periods; k++) {
            accumulated += netCoupon * Math.pow(growth, periods - k);
        }
        return accumulated + netRedemption;
    }
}
