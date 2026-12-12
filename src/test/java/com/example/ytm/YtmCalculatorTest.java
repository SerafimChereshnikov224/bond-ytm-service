package com.example.ytm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class YtmCalculatorTest {

    private static final double EPS = 1e-9;

    @Test
    @DisplayName("Bond bought at par without tax yields exactly the coupon rate")
    void parBondYieldsCouponRate() {
        YtmCalculator.Result result = YtmCalculator.calculate(
                new YtmCalculator.Params(1000, 0.08, 2, 5, 1000, 0));

        assertEquals(0.08, result.nominalYtm(), EPS);
        assertEquals(Math.pow(1.04, 2) - 1, result.effectiveYtm(), EPS);
        assertEquals(40.0, result.netCoupon(), EPS);
        assertEquals(1000.0, result.netRedemption(), EPS);
        assertEquals(10, result.periods());
    }

    @Test
    @DisplayName("Zero coupon bond: yield matches the closed form solution")
    void zeroCouponBond() {
        YtmCalculator.Result result = YtmCalculator.calculate(
                new YtmCalculator.Params(1000, 0, 1, 5, 950, 0));

        double expected = Math.pow(1000.0 / 950.0, 1.0 / 5.0) - 1;
        assertEquals(expected, result.nominalYtm(), EPS);
        assertEquals(expected, result.effectiveYtm(), EPS);
        assertEquals(0.0, result.netCoupon(), EPS);
    }

    @Test
    @DisplayName("Discount is taxed, coupons are taxed: yield drops against the untaxed case")
    void taxReducesYield() {
        YtmCalculator.Params noTax = new YtmCalculator.Params(1000, 0.10, 2, 5, 900, 0);
        YtmCalculator.Params withTax = new YtmCalculator.Params(1000, 0.10, 2, 5, 900, 0.13);

        YtmCalculator.Result clean = YtmCalculator.calculate(noTax);
        YtmCalculator.Result taxed = YtmCalculator.calculate(withTax);

        assertTrue(taxed.nominalYtm() < clean.nominalYtm());
        assertEquals(50.0, clean.netCoupon(), EPS);
        assertEquals(43.5, taxed.netCoupon(), EPS);
        assertEquals(987.0, taxed.netRedemption(), EPS);
        assertEquals(13.0, 1000 - taxed.netRedemption(), EPS);
    }

    @Test
    @DisplayName("Premium price is not taxed as a discount and lowers the yield")
    void premiumPriceHasNoDiscountTax() {
        YtmCalculator.Result result = YtmCalculator.calculate(
                new YtmCalculator.Params(1000, 0.06, 1, 3, 1100, 0.13));

        assertEquals(1000.0, result.netRedemption(), EPS);
        assertTrue(result.nominalYtm() < 0.06);
        assertTrue(result.nominalYtm() > 0);
    }

    @Test
    @DisplayName("Reinvested future value is consistent with the found yield")
    void futureValueMatchesCompoundGrowth() {
        YtmCalculator.Params params = new YtmCalculator.Params(1000, 0.09, 4, 4, 970, 0.13);
        YtmCalculator.Result result = YtmCalculator.calculate(params);

        double growth = 1 + result.nominalYtm() / params.couponsPerYear();
        double expectedFutureValue = params.purchasePrice() * Math.pow(growth, result.periods());

        assertEquals(expectedFutureValue, result.futureValue(), 1e-6);
        assertEquals(expectedFutureValue / params.purchasePrice() - 1, result.totalReturn(), 1e-9);
        assertEquals(Math.pow(growth, params.couponsPerYear()) - 1, result.effectiveYtm(), EPS);
    }

    @Test
    @DisplayName("Present value of the cash flow at the found yield equals the purchase price")
    void roundTripByPresentValue() {
        YtmCalculator.Params params = new YtmCalculator.Params(1000, 0.075, 2, 7, 942.5, 0.13);
        YtmCalculator.Result result = YtmCalculator.calculate(params);

        double growth = 1 + result.nominalYtm() / params.couponsPerYear();
        double pv = 0;
        for (int k = 1; k <= result.periods(); k++) {
            pv += result.netCoupon() / Math.pow(growth, k);
        }
        pv += result.netRedemption() / Math.pow(growth, result.periods());

        assertEquals(params.purchasePrice(), pv, 1e-6);
    }

    @Test
    @DisplayName("Invalid parameters are rejected")
    void invalidParameters() {
        assertThrows(IllegalArgumentException.class,
                () -> new YtmCalculator.Params(0, 0.08, 2, 5, 1000, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new YtmCalculator.Params(1000, -0.01, 2, 5, 1000, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new YtmCalculator.Params(1000, 0.08, 3, 5, 1000, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new YtmCalculator.Params(1000, 0.08, 2, 0, 1000, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new YtmCalculator.Params(1000, 0.08, 2, 5, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new YtmCalculator.Params(1000, 0.08, 2, 5, 1000, 1.5));
    }
}
