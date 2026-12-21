package pl.agh.edu.targi.raport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public record UmowaRaportDto(
        String numerUmowy,
        String klient,
        BigDecimal powierzchniaM2,
        BigDecimal kwota) {

    public String opis() {
        return "Umowa " + numerUmowy + " zawarta z " + klient
                + " na " + sformatowanaPowierzchnia() + " m² za kwotę "
                + sformatowanaKwota() + " zł.";
    }

    public String sformatowanaPowierzchnia() {
        return formatujPowierzchnie(powierzchniaM2);
    }

    public String sformatowanaKwota() {
        return formatujKwote(kwota);
    }

    public static String formatujPowierzchnie(BigDecimal wartosc) {
        DecimalFormat format = new DecimalFormat("#,##0.##", polskieSymbole());
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(wartosc);
    }

    public static String formatujKwote(BigDecimal wartosc) {
        DecimalFormat format = new DecimalFormat("#,##0.00", polskieSymbole());
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(wartosc);
    }

    private static DecimalFormatSymbols polskieSymbole() {
        DecimalFormatSymbols symbole = DecimalFormatSymbols.getInstance(Locale.of("pl", "PL"));
        symbole.setDecimalSeparator(',');
        symbole.setGroupingSeparator(' ');
        return symbole;
    }
}
