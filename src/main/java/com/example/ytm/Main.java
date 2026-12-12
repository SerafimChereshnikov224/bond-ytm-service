package com.example.ytm;

import java.util.Locale;

public final class Main {

    private static final String USAGE = """
            Usage:
              java -jar bond-ytm-service.jar --face <nominal> --coupon <percent> --m <1|2|4|12>
                                              --years <n> --price <dirty price> [--tax <percent>] [--json]
            Example:
              java -jar bond-ytm-service.jar --face 1000 --coupon 8 --m 2 --years 5 --price 950 --tax 13
            """;

    private Main() {
    }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println(USAGE);
            System.exit(1);
        }
    }

    private static void run(String[] args) {
        double face = 1000;
        double couponPercent = 0;
        int frequency = 2;
        int years = 1;
        double price = 1000;
        double taxPercent = 0;
        boolean json = false;

        for (int i = 0; i < args.length; i++) {
            String key = args[i];
            if ("--json".equals(key)) {
                json = true;
                continue;
            }
            if (i + 1 >= args.length) {
                throw new IllegalArgumentException("missing value for " + key);
            }
            String value = args[++i];
            switch (key) {
                case "--face" -> face = parse(key, value);
                case "--coupon" -> couponPercent = parse(key, value);
                case "--m" -> frequency = (int) parse(key, value);
                case "--years" -> years = (int) parse(key, value);
                case "--price" -> price = parse(key, value);
                case "--tax" -> taxPercent = parse(key, value);
                default -> throw new IllegalArgumentException("unknown option " + key);
            }
        }

        YtmCalculator.Params params = new YtmCalculator.Params(
                face, couponPercent / 100, frequency, years, price, taxPercent / 100);
        YtmCalculator.Result result = YtmCalculator.calculate(params);

        System.out.print(json ? toJson(params, result) : toText(params, result));
    }

    private static double parse(String key, String raw) {
        try {
            return Double.parseDouble(raw.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid number for " + key + ": " + raw);
        }
    }

    private static String toText(YtmCalculator.Params p, YtmCalculator.Result r) {
        return String.format(Locale.ROOT, """
                Bond YTM calculation
                  face value ................. %s
                  coupon rate ................ %s %%
                  coupons per year ........... %d
                  years to maturity .......... %d
                  purchase price ............. %s
                  tax rate ................... %s %%
                  tax on discount ............ %s
                  periods .................... %d
                  net coupon ................. %s
                  net redemption ............. %s
                  nominal YTM ................ %s %%
                  effective YTM .............. %s %%
                  future value ............... %s
                  total return ............... %s %%
                  bisection iterations ....... %d
                """,
                money(p.faceValue()), percent(p.couponRate()), p.couponsPerYear(), p.yearsToMaturity(),
                money(p.purchasePrice()), percent(p.taxRate()),
                money(p.taxRate() * Math.max(0, p.faceValue() - p.purchasePrice())),
                r.periods(), money(r.netCoupon()), money(r.netRedemption()),
                percent(r.nominalYtm()), percent(r.effectiveYtm()),
                money(r.futureValue()), percent(r.totalReturn()), r.iterations());
    }

    private static String toJson(YtmCalculator.Params p, YtmCalculator.Result r) {
        return String.format(Locale.ROOT, """
                {
                  "faceValue": %s,
                  "couponRate": %s,
                  "couponsPerYear": %d,
                  "yearsToMaturity": %d,
                  "purchasePrice": %s,
                  "taxRate": %s,
                  "periods": %d,
                  "netCoupon": %s,
                  "netRedemption": %s,
                  "nominalYtm": %s,
                  "effectiveYtm": %s,
                  "futureValue": %s,
                  "totalReturn": %s,
                  "iterations": %d
                }
                """,
                number(p.faceValue()), number(p.couponRate()), p.couponsPerYear(), p.yearsToMaturity(),
                number(p.purchasePrice()), number(p.taxRate()), r.periods(),
                number(r.netCoupon()), number(r.netRedemption()),
                number(r.nominalYtm()), number(r.effectiveYtm()),
                number(r.futureValue()), number(r.totalReturn()), r.iterations());
    }

    private static String money(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }

    private static String percent(double value) {
        return String.format(Locale.ROOT, "%.6f", value * 100);
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.10f", value);
    }
}
